package vn.tqd.mobilemall.mallservice.production_service.service.impls;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.order_service.repository.OrderItemRepository;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductCreateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductUpdateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ISoldQtyProjection;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductDetailResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSkuResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSummaryResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.*;
import vn.tqd.mobilemall.mallservice.production_service.mapper.ProductMapper;
import vn.tqd.mobilemall.mallservice.production_service.mapper.ProductSkuMapper;
import vn.tqd.mobilemall.mallservice.production_service.repository.*;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductService;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductSkuService;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSaleItem;
import vn.tqd.mobilemall.mallservice.promotion_service.repository.FlashSaleItemRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;
import vn.tqd.mobilemall.mallservice.service.RedisService;

import java.text.Normalizer;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductServiceImpl implements ProductService {

    // Dependencies
    private final ProductRepository productRepository;
    private final ProductSkuRepository skuRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final OrderItemRepository orderItemRepository;
    private final FlashSaleItemRepository flashSaleItemRepository;

    // Mappers
    private final ProductMapper productMapper;
    private final ProductSkuMapper productSkuMapper;

    // Redis
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisService redisService;
    private final ProductSkuService skuService;

    @Lazy // Tránh vòng lặp dependency
    @Autowired
    private FlashSaleService flashSaleService;

    @Autowired
    @Lazy
    private ProductService self; // Inject chính nó để gọi hàm Cache
    // Utils Regex
    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");

    // =========================================================================
    // 1. CREATE PRODUCT (WRITE)
    // =========================================================================
    @Override
    @Transactional
    public String createProduct(ProductCreateRequest request) {
        // 1. Validate Category & Brand
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục không tồn tại"));
        Brand brand = brandRepository.findById(request.getBrandId())
                .orElseThrow(() -> new ResourceNotFoundException("Thương hiệu không tồn tại"));

        // 2. Map dữ liệu & Set ID
        Product product = productMapper.toEntity(request);
        product.setId(UUID.randomUUID().toString());
        product.setCategory(category);
        product.setBrand(brand);
        product.setIsActive(true); // Mặc định active khi tạo mới
        product.setIsDeleted(false);

        // 3. Tạo Slug (SEO Friendly)
        String slug = generateSlug(product.getName());
        if (productRepository.existsBySlug(slug)) {
            slug += "-" + UUID.randomUUID().toString().substring(0, 4);
        }
        product.setSlug(slug);

        // 4. Xử lý SKU (Phiên bản sản phẩm)
        if (request.getSkus() != null && !request.getSkus().isEmpty()) {
            List<ProductSku> skuEntities = new ArrayList<>();
            for (ProductCreateRequest.SkuRequest skuReq : request.getSkus()) {
                if (skuRepository.existsBySkuCode(skuReq.getSkuCode())) {
                    throw new RuntimeException("Mã SKU đã tồn tại: " + skuReq.getSkuCode());
                }
                ProductSku sku = productSkuMapper.toEntity(skuReq);
                sku.setId(UUID.randomUUID().toString());
                sku.setProduct(product);
                skuEntities.add(sku);
            }
            product.setSkus(skuEntities);
        }

        // 5. Xử lý Ảnh
        if (request.getImageUrls() != null && !request.getImageUrls().isEmpty()) {
            List<ProductImage> imageEntities = new ArrayList<>();
            for (String url : request.getImageUrls()) {
                ProductImage img = ProductImage.builder()
                        .imageUrl(url)
                        .isThumbnail(false)
                        .product(product)
                        .build();
                imageEntities.add(img);
            }
            product.setImages(imageEntities);
        }

        productRepository.save(product);
        return product.getId();
    }

    // =========================================================================
    // 2. UPDATE PRODUCT (WRITE - Cần xóa Cache)
    // =========================================================================
    @Override
    @Transactional
    public void updateProduct(String productId, ProductUpdateRequest request) {
        Product existingProduct = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));

        // --- BƯỚC QUAN TRỌNG: XÓA CACHE CŨ ---
        // Ta phải xóa cả 2 loại key cache vì thông tin sản phẩm thay đổi
        clearProductCache(existingProduct.getId(), existingProduct.getSlug());
        // -------------------------------------

        // 1. Update thông tin cơ bản
        productMapper.updateProductFromRequest(request, existingProduct);

        // 2. Update Category
        if (StringUtils.hasText(request.getCategoryId())
                && !request.getCategoryId().equals(existingProduct.getCategory().getId())) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            existingProduct.setCategory(category);
        }

        // 3. Update Brand
        if (StringUtils.hasText(request.getBrandId())
                && !request.getBrandId().equals(existingProduct.getBrand().getId())) {
            Brand brand = brandRepository.findById(request.getBrandId())
                    .orElseThrow(() -> new ResourceNotFoundException("Brand not found"));
            existingProduct.setBrand(brand);
        }

        // 4. Update SKU
        if (request.getSkus() != null) {
            processSkuUpdate(existingProduct, request.getSkus());
        }

        // 5. Update Images (Xóa cũ thêm mới hoàn toàn để đơn giản hóa logic)
        if (request.getImageUrls() != null) {
            existingProduct.getImages().clear(); // Hibernate orphanRemoval sẽ xóa record cũ
            for (String url : request.getImageUrls()) {
                ProductImage img = ProductImage.builder()
                        .imageUrl(url)
                        .product(existingProduct)
                        .build();
                existingProduct.getImages().add(img);
            }
        }

        productRepository.save(existingProduct);
    }

    // Logic xử lý SKU con
    private void processSkuUpdate(Product product, List<ProductUpdateRequest.SkuUpdateRequest> skuRequests) {
        for (ProductUpdateRequest.SkuUpdateRequest skuReq : skuRequests) {

            // CASE 1: THÊM MỚI SKU
            if (!StringUtils.hasText(skuReq.getId())) {
                if (skuRepository.existsBySkuCode(skuReq.getSkuCode())) {
                    throw new RuntimeException("Duplicate SKU Code: " + skuReq.getSkuCode());
                }
                ProductSku newSku = new ProductSku();
                // Map thủ công hoặc dùng mapper
                newSku.setId(UUID.randomUUID().toString());
                newSku.setSkuCode(skuReq.getSkuCode());
                newSku.setPrice(skuReq.getPrice());
                newSku.setOriginalPrice(skuReq.getOriginalPrice());
                newSku.setStockQuantity(skuReq.getStockQuantity());
                newSku.setSpecs(skuReq.getSpecs()); // JSON Map
                newSku.setImageUrl(skuReq.getImageUrl());

                newSku.setProduct(product);
                product.getSkus().add(newSku); // Add vào list hiện tại
                continue;
            }

            // CASE 2 & 3: TÌM SKU CŨ
            ProductSku existingSku = product.getSkus().stream()
                    .filter(s -> s.getId().equals(skuReq.getId()))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("SKU not found: " + skuReq.getId()));

            // Optimistic Locking Check
            if (skuReq.getVersion() != null && !skuReq.getVersion().equals(existingSku.getVersion())) {
                throw new RuntimeException("Dữ liệu SKU đã bị thay đổi bởi người khác. Vui lòng tải lại.");
            }

            // CASE 2: XÓA SKU
            if (Boolean.TRUE.equals(skuReq.getIsDeleted())) {
                product.getSkus().remove(existingSku);
                skuRepository.delete(existingSku);
            }
            // CASE 3: UPDATE SKU
            else {
                productSkuMapper.updateEntityFromRequest(skuReq, existingSku);
            }
        }
    }

    // =========================================================================
    // 3. DELETE OPERATIONS (WRITE - Cần xóa Cache)
    // =========================================================================

    @Override
    @Transactional
    public void deleteProduct(String productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));

        // Xóa Cache trước khi xóa DB
        clearProductCache(product.getId(), product.getSlug());

        // Soft delete
        product.setIsDeleted(true);
        product.setIsActive(false);
        productRepository.save(product);
    }

    @Override
    @Transactional
    public void deleteProductSku(String skuId) {
        ProductSku productSku = skuRepository.findById(skuId)
                .orElseThrow(() -> new ResourceNotFoundException("SKU không tồn tại"));

        // QUAN TRỌNG: Khi xóa 1 SKU, thông tin Product cha bị thay đổi.
        // Phải xóa Cache của Product cha.
        Product parentProduct = productSku.getProduct();
        clearProductCache(parentProduct.getId(), parentProduct.getSlug());

        skuRepository.delete(productSku);
    }

    // =========================================================================
    // 4. READ OPERATIONS (READ - Có Cache)
    // =========================================================================

    @Override

    @Cacheable(value = "product_detail", key = "#slug")

    public ProductDetailResponse getProductBaseInfo(String slug) {

// 1. Lấy từ DB

        Product product = productRepository.findBySlugWithSkus(slug)

                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));



// 2. Map sang DTO (Dữ liệu gốc, chưa có FlashSale hay Realtime Sold)

        return productMapper.toDetailResponse(product);

    }
    // Hàm này CHỈ lấy thông tin tĩnh từ DB -> ĐƯỢC PHÉP CACHE
    @Override
    public ProductDetailResponse getProductBySlug(String slug) {
        // 1. Lấy dữ liệu Tĩnh
        ProductDetailResponse response = self.getProductBaseInfo(slug);

        // 2. ENRICH DATA (Dữ liệu động)
        if (response.getSkus() != null) {
            response.getSkus().forEach(skuDto -> {

                // ======================================================
                // A. LẤY SỐ LƯỢNG ĐÃ BÁN (AN TOÀN)
                // ======================================================
                int realSoldQty = 0;
                try {
                    // Ưu tiên Redis
                    realSoldQty = redisService.getSoldQuantity(skuDto.getSkuId());
                } catch (Exception e) {
                    log.error("Redis SoldQty Error (SKU: {}). Fallback DB.", skuDto.getSkuId());
                    // Fallback DB
                    realSoldQty = orderItemRepository.sumSoldQuantityBySkuId(skuDto.getSkuId());
                }

                // Set luôn vào DTO, dùng biến 'realSoldQty' đã tính toán an toàn
                skuDto.setSoldQuantity(realSoldQty);

                // ======================================================
                // B. KIỂM TRA FLASH SALE (AN TOÀN)
                // ======================================================
                FlashSaleItem fsItem = null;
                try {
                    // Ưu tiên Redis
                    fsItem = flashSaleService.getActiveFlashSaleItem(skuDto.getSkuId());
                } catch (Exception e) {
                    log.error("Redis FlashSale Error (SKU: {}). Fallback DB.", skuDto.getSkuId());
                    // Fallback DB
                    fsItem = flashSaleItemRepository.findActiveItemBySkuId(skuDto.getSkuId()).orElse(null);
                }
// Mặc định lấy từ Cache (Cũ)
                int currentRealStock = skuDto.getStockQuantity();

                // [KHUYẾN NGHỊ] Nên lấy Stock mới nhất từ Redis (hoặc DB)
                // Vì Stock thay đổi liên tục, không tin tưởng Cache tĩnh được
                try {
                    // Nếu bạn có lưu Stock thường trên Redis thì lấy ở đây:
                    // currentRealStock = redisService.getStock(skuDto.getSkuId());

                    // [TẠM THỜI] Nếu chưa có Redis Stock thường, gọi thẳng DB (Query nhẹ)
                    Integer dbStock = skuRepository.getStockQuantity(skuDto.getSkuId());
                    if (dbStock != null) {
                        currentRealStock = dbStock;
                    }
                } catch (Exception e) {
                    log.error("Lỗi lấy Stock: {}", e.getMessage());
                }

                // ======================================================
                // D. MAP DỮ LIỆU CUỐI CÙNG
                // ======================================================
                if (fsItem != null) {
                    // ... (Logic Flash Sale giữ nguyên) ...

                    skuDto.setFlashSale(true);
                    skuDto.setPrice(fsItem.getSalePrice());

                    // Logic tính tồn kho Flash Sale hiển thị
                    int fsRemaining = fsItem.getTotalQuantity() - fsItem.getSoldQuantity();
                    if (fsRemaining < 0) fsRemaining = 0;

                    // Nếu tồn Flash Sale > Tồn thực tế (Lỗi logic data) -> Hiển thị tồn thực tế
                    if (fsRemaining > currentRealStock) {
                        fsRemaining = currentRealStock;
                    }
                    skuDto.setStockQuantity(fsRemaining);

                } else {
                    // --- LOGIC HÀNG THƯỜNG ---
                    skuDto.setFlashSale(false);

                    // [QUAN TRỌNG] GHI ĐÈ STOCK CŨ BẰNG STOCK MỚI VỪA QUERY
                    skuDto.setStockQuantity(currentRealStock);
                }
            });
        }

        return response;
    }

    // B. Lấy chi tiết theo ID (Cho Admin/Internal Service - Cache 2)
    @Override
    @Cacheable(value = "product_detail", key = "#id")
    @Transactional(readOnly = true)
    public ProductDetailResponse getProductById(String id) {
        // 1. Lấy từ DB
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));

        // 2. Map sang DTO (Lúc này soldQuantity đang là 0)
        ProductDetailResponse response = productMapper.toDetailResponse(product);

        // 3. --- THÊM ĐOẠN NÀY ---
        // Gọi Redis để lấy số lượng đã bán cập nhật vào DTO
        if (response.getSkus() != null) {
            response.getSkus().forEach(skuDto -> {
                // Gọi hàm getSoldQuantity bạn đã viết bên RedisService
                int soldQty = redisService.getSoldQuantity(skuDto.getSkuId());
                skuDto.setSoldQuantity(soldQty);
            });
        }
        // ------------------------

        return response;
    }

    // C. Tìm kiếm / Lấy danh sách (Trả về Summary - Không Cache hoặc cache ngắn hạn)
    @Override
    @Transactional(readOnly = true)
    public Page<ProductSummaryResponse> searchProducts(String keyword, String categoryId, String brandId, Pageable pageable) {
        // Sử dụng một hàm repository duy nhất để xử lý Dynamic Query
        Page<Product> productPage = productRepository.searchProducts(keyword, categoryId, brandId, pageable);
        return productPage.map(productMapper::toSummaryResponse);
    }

    // D. Batch request (Cho Cart/Order Service)
    @Override
    @Transactional(readOnly = true)
    public List<ProductSummaryResponse> getProductsByIds(List<String> ids) {
        List<Product> products = productRepository.findAllById(ids);
        return products.stream().map(productMapper::toSummaryResponse).toList();
    }
    @Override
    public List<ProductSkuResponse> getBestSellers(int limit) {
        // 1. Lấy danh sách SKU ID từ Redis ZSET (Chỉ tốn < 1ms)
        Set<Object> topSkuIdsObj = redisService.getTopSellingSkuIds(limit);

        if (topSkuIdsObj == null || topSkuIdsObj.isEmpty()) {
            // Nếu Redis chưa có dữ liệu (lần đầu chạy), có thể fallback về DB
            // return skuRepository.findTopSellingInDb(limit)...
            return new ArrayList<>();
        }

        // Convert Set<Object> sang List<String>
        List<String> topSkuIds = topSkuIdsObj.stream()
                .map(Object::toString)
                .toList();

        // 2. Lấy chi tiết sản phẩm từ các ID đó
        // Lưu ý: Hàm getSkusByIds này nên có @Cacheable như đã bàn ở bài trước
        // Để tránh query DB lặp lại
        List<ProductSkuResponse> bestSellers = skuService.getSkusByIds(topSkuIds);

        // 3. (Quan trọng) Redis trả về ID đã sắp xếp, nhưng query DB IN(...) có thể làm mất thứ tự
        // Nên ta phải sort lại List kết quả theo đúng thứ tự của List ID ban đầu
        Map<String, ProductSkuResponse> map = bestSellers.stream()
                .collect(Collectors.toMap(ProductSkuResponse::getSkuId, Function.identity()));

        List<ProductSkuResponse> sortedResult = new ArrayList<>();
        for (String id : topSkuIds) {
            if (map.containsKey(id)) {
                sortedResult.add(map.get(id));
            }
        }

        return sortedResult;
    }
    @Override
    @Transactional(readOnly = true)
    public void restoreSoldQuantitiesIfMissing() {
        log.info("---- RECOVERY: Kiểm tra Cache Best Seller ----");

        // 1. [QUAN TRỌNG] Kiểm tra xem Redis đã có dữ liệu chưa?
        // Nếu ĐÃ CÓ key này rồi -> Return luôn, không làm gì cả (Tiết kiệm tài nguyên)
        if (redisService.hasBestSellerData()) {
            log.info("Redis Best Seller vẫn còn dữ liệu. Bỏ qua việc nạp lại.");
            return;
        }

        log.warn("Phát hiện mất Cache Best Seller! Đang tiến hành tính toán lại từ DB...");

        // 2. Lấy danh sách tổng hợp từ DB (Chỉ chạy khi Redis trống)
        List<ISoldQtyProjection> stats = orderItemRepository.sumSoldQuantityForAllSkus();

        if (stats.isEmpty()) {
            log.info("Database chưa có đơn hàng nào để nạp.");
            return;
        }

        // 3. Nạp lại từng cái
        for (ISoldQtyProjection stat : stats) {
            try {
                // ZADD (Tạo mới key và add member)
                if (stat.getTotalSold() != null && stat.getTotalSold() > 0) {
                    redisService.setSoldQuantityScore(stat.getSkuId(), stat.getTotalSold());
                }
            } catch (Exception e) {
                log.error("Lỗi sync SKU {}: {}", stat.getSkuId(), e.getMessage());
            }
        }
        log.info("---- RECOVERY DONE: Đã khôi phục {} SKUs vào Redis ----", stats.size());
    }

//    @Override
//    public ProductSummaryResponse getProductSummaryBySkuId(String skuId) {
//        Product product= productRepository.findProductBySkuId(skuId)
//                .orElseThrow(()-> new ResourceNotFoundException("Không tìm thấy sản phẩm"));
//        return productMapper.toSummaryResponse(product);
//    }
    // =========================================================================
    // 5. PRIVATE UTILS
    // =========================================================================

    /**
     * Hàm helper để xóa cache ở cả 2 nơi (ID và Slug)
     * Tránh việc code lặp lại nhiều lần
     */
    private void clearProductCache(String productId, String slug) {
        // Xóa key cache theo Slug (User hay dùng)
        String slugKey = "product_detail::" + slug;
        redisTemplate.delete(slugKey);

        // Xóa key cache theo ID (Admin/System hay dùng)
        String idKey = "product_detail::" + productId;
        redisTemplate.delete(idKey);

        log.info("Cleared cache for Product: ID={} | Slug={}", productId, slug);
    }

    private String generateSlug(String input) {
        if (!StringUtils.hasText(input)) {
            return "";
        }
        String nowhitespace = WHITESPACE.matcher(input).replaceAll("-");
        String normalized = Normalizer.normalize(nowhitespace, Normalizer.Form.NFD);
        String slug = NONLATIN.matcher(normalized).replaceAll("");
        return slug.toLowerCase(Locale.ENGLISH);
    }
    public int getSoldQuantitySafe(String skuId) {
        try {
            // 1. Thử lấy từ Redis (Rất nhanh)
            return redisService.getSoldQuantity(skuId);
        } catch (Exception e) {
            log.error("Redis tèo rồi! Đang tính tổng trực tiếp từ DB cho SKU: {}", skuId);

            // 2. Fallback: Query trực tiếp từ bảng OrderItem
            // (Chậm hơn chút nhưng đảm bảo luôn có dữ liệu)
            return orderItemRepository.sumSoldQuantityBySkuId(skuId);
        }
    }
    @Override
    @Transactional(readOnly = true)
    public void syncAllSoldQuantitiesToRedis() {
        log.info("---- START SYNC: Tính toán lại Best Seller từ OrderItem ----");

        // 1. Lấy danh sách tổng hợp từ DB (Dùng hàm Group By ở Bước 1)
        List<ISoldQtyProjection> stats = orderItemRepository.sumSoldQuantityForAllSkus();

        // 2. Xóa key cũ trong Redis đi cho sạch (Optional)
        // redisService.delete("product:best_sellers");

        // 3. Nạp lại từng cái
        for (ISoldQtyProjection stat : stats) {
            try {
                // ZADD (Ghi đè điểm số)
                redisService.setSoldQuantityScore(stat.getSkuId(), stat.getTotalSold());
            } catch (Exception e) {
                log.error("Lỗi sync SKU {}: {}", stat.getSkuId(), e.getMessage());
            }
        }
        log.info("---- END SYNC: Đã đồng bộ {} SKUs ----", stats.size());
    }
}
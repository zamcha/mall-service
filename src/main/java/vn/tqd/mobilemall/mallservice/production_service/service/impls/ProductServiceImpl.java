package vn.tqd.mobilemall.mallservice.production_service.service.impls;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils; // Dùng thư viện có sẵn của Spring
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductCreateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductUpdateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductDetailResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSummaryResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.*;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.production_service.mapper.ProductMapper;
import vn.tqd.mobilemall.mallservice.production_service.mapper.ProductSkuMapper;
import vn.tqd.mobilemall.mallservice.production_service.repository.*;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductService;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductSkuRepository skuRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductMapper productMapper;
    private final ProductSkuMapper productSkuMapper;

    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");

    // =========================================================================
    // 1. CREATE PRODUCT
    // =========================================================================
    @Override
    @Transactional
    public String createProduct(ProductCreateRequest request) {
        // 1. Validate Category & Brand tồn tại
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục không tồn tại"));
        Brand brand = brandRepository.findById(request.getBrandId())
                .orElseThrow(() -> new ResourceNotFoundException("Thương hiệu không tồn tại"));

        // 2. Map dữ liệu cơ bản từ Request -> Entity
        Product product = productMapper.toEntity(request);
        product.setId(UUID.randomUUID().toString()); // Tạo UUID thủ công
        product.setCategory(category);
        product.setBrand(brand);

        // 3. Tạo Slug từ tên sản phẩm (Quan trọng cho SEO)
        String slug = generateSlug(product.getName());
        if (productRepository.existsBySlug(slug)) {
            // Nếu trùng slug, thêm chuỗi random ngắn vào sau
            slug += "-" + UUID.randomUUID().toString().substring(0, 4);
        }
        product.setSlug(slug);

        // 4. Xử lý danh sách SKU (Phiên bản)
        if (request.getSkus() != null && !request.getSkus().isEmpty()) {
            List<ProductSku> skuEntities = new ArrayList<>();
            for (ProductCreateRequest.SkuRequest skuReq : request.getSkus()) {
                // Check trùng mã SKU code ngay lúc tạo
                if (skuRepository.existsBySkuCode(skuReq.getSkuCode())) {
                    throw new RuntimeException("Mã SKU đã tồn tại: " + skuReq.getSkuCode());
                }

                ProductSku sku = productSkuMapper.toEntity(skuReq);
                sku.setId(UUID.randomUUID().toString());
                sku.setProduct(product); // Gán quan hệ cha-con
                skuEntities.add(sku);
            }
            product.setSkus(skuEntities);
        }

        if (request.getImageUrls() != null && !request.getImageUrls().isEmpty()) {
            List<ProductImage> imageEntities = new ArrayList<>();
            for (String url : request.getImageUrls()) {
                ProductImage img = ProductImage.builder()
                        .imageUrl(url)
                        .isThumbnail(false) // Mặc định ảnh trong album không phải thumb
                        .product(product)   // QUAN TRỌNG: Gán cha
                        .build();
                imageEntities.add(img);
            }
            product.setImages(imageEntities);
        }

        productRepository.save(product);
        return product.getId();
    }

    // =========================================================================
    // 2. UPDATE PRODUCT
    // =========================================================================
    @Override
    @Transactional
    public void updateProduct(String productId, ProductUpdateRequest request) {
        // 1. Load Product cũ
        Product existingProduct = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tìm thấy"));

        // 2. Update thông tin cơ bản (Tên, Mô tả, Active...)
        productMapper.updateProductFromRequest(request, existingProduct);

        // Update Slug nếu tên thay đổi (Tùy chọn, ở đây mình giữ nguyên slug cũ để tránh hỏng link SEO)
        // Nếu bạn muốn đổi slug theo tên mới thì uncomment dòng dưới:
        // existingProduct.setSlug(generateSlug(request.getName()));

        // Update Category nếu có thay đổi
        if (StringUtils.hasText(request.getCategoryId())
                && !request.getCategoryId().equals(existingProduct.getCategory().getId())) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            existingProduct.setCategory(category);
        }

        // Update Brand nếu có thay đổi
        if (StringUtils.hasText(request.getBrandId())
                && !request.getBrandId().equals(existingProduct.getBrand().getId())) {
            Brand brand = brandRepository.findById(request.getBrandId())
                    .orElseThrow(() -> new ResourceNotFoundException("Brand not found"));
            existingProduct.setBrand(brand);
        }

        // 3. Xử lý Update SKU (Phức tạp nhất)
        if (request.getSkus() != null) {
            processSkuUpdate(existingProduct, request.getSkus());
        }

        // 4. Xử lý Update Image (Xóa cũ thêm mới)
        if (request.getImageUrls() != null) {
            // 1. Xóa ảnh cũ trong DB
            existingProduct.getImages().clear(); // Clear list trong Hibernate context

            // 2. Thêm ảnh mới
            if (!request.getImageUrls().isEmpty()) {
                for (String url : request.getImageUrls()) {
                    ProductImage img = ProductImage.builder()
                            .imageUrl(url)
                            .product(existingProduct)
                            .build();
                    existingProduct.getImages().add(img);
                }
            }
            // Lưu ý: Vì set CascadeType.ALL + orphanRemoval=true ở Entity
            // nên khi save(existingProduct), Hibernate sẽ tự xóa ảnh cũ và insert ảnh mới.
        }

        productRepository.save(existingProduct);
    }

    // Logic tách riêng để xử lý SKU
    private void processSkuUpdate(Product product, List<ProductUpdateRequest.SkuUpdateRequest> skuRequests) {
        for (ProductUpdateRequest.SkuUpdateRequest skuReq : skuRequests) {

            // CASE A: THÊM MỚI SKU (ID null hoặc rỗng)
            if (!StringUtils.hasText(skuReq.getId())) {
                if (skuRepository.existsBySkuCode(skuReq.getSkuCode())) {
                    throw new RuntimeException("Mã SKU đã tồn tại: " + skuReq.getSkuCode());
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

            // CASE B & C: CẬP NHẬT HOẶC XÓA (Có ID)
            ProductSku existingSku = product.getSkus().stream()
                    .filter(s -> s.getId().equals(skuReq.getId()))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("SKU không tồn tại trong sản phẩm này: " + skuReq.getId()));

            // Kiểm tra Version (Optimistic Locking)
            if (skuReq.getVersion() != null && !skuReq.getVersion().equals(existingSku.getVersion())) {
                throw new RuntimeException("Dữ liệu SKU " + existingSku.getSkuCode() + " đã thay đổi. Vui lòng tải lại trang.");
            }

            if (Boolean.TRUE.equals(skuReq.getIsDeleted())) {
                // CASE C: XÓA SKU
                // Remove khỏi list cha, cấu hình orphanRemoval=true trong Entity (hoặc xóa tay repository)
                product.getSkus().remove(existingSku);
                skuRepository.delete(existingSku); // Xóa cứng khỏi DB
            } else {
                // CASE B: UPDATE SKU
                productSkuMapper.updateEntityFromRequest(skuReq, existingSku);
            }
        }
    }

    // =========================================================================
    // 3. READ OPERATIONS
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public ProductDetailResponse getProductBySlug(String slug) {
        Product product = productRepository.findBySlugWithSkus(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));
        productRepository.findBySlugWithImages(slug);
        // MapStruct tự động map hết data sang DTO
        return productMapper.toDetailResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductSummaryResponse> searchProducts(String keyword, String categoryId, String brandId, Pageable pageable) {
        Page<Product> productPage = productRepository.searchProducts(keyword, categoryId, brandId, pageable);
        return productPage.map(productMapper::toSummaryResponse);
    }

    @Override
    @Transactional
    public void deleteProduct(String productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));

        // Soft delete
        product.setIsDeleted(true);
        product.setIsActive(false);
        productRepository.save(product);
    }

    @Override
    public void deleteProductSku(String skuId) {
        ProductSku productSku = skuRepository.findById(skuId)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại") );
        skuRepository.delete(productSku);
    }

    // =========================================================================
    // 4. UTILS (Slug Generation)
    // =========================================================================
    private String generateSlug(String input) {
        if (!StringUtils.hasText(input)) {
            return "";
        }
        String nowhitespace = WHITESPACE.matcher(input).replaceAll("-");
        String normalized = Normalizer.normalize(nowhitespace, Normalizer.Form.NFD);
        String slug = NONLATIN.matcher(normalized).replaceAll("");
        return slug.toLowerCase(Locale.ENGLISH);
    }
    @Override
    public Page<ProductDetailResponse> getAllProducts(Pageable pageable) {
        Page<Product> productPage = productRepository.findAll(pageable);
        return productPage.map(productMapper::toDetailResponse);
    }

    @Override
    public Page<ProductSummaryResponse> getSummaryProduct(Pageable pageable) {
        Page<Product> productPage = productRepository.findAll(pageable);
        return productPage.map(productMapper:: toSummaryResponse);
    }

}
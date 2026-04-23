package vn.tqd.mobilemall.mallservice.production_service.service.impls;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSkuResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.Product;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductSku;
import vn.tqd.mobilemall.mallservice.production_service.mapper.ProductSkuMapper;
import vn.tqd.mobilemall.mallservice.production_service.repository.ProductSkuRepository;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductSkuService;
import vn.tqd.mobilemall.mallservice.service.RedisService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductSkuServiceImpl implements ProductSkuService {

    private final ProductSkuRepository skuRepository;
    private final ProductSkuMapper skuMapper;
    private final RedisTemplate<String, Object> redisTemplate; // Inject Redis để xóa cache
    private final RedisService redisService;

    // =========================================================================
    // 1. READ OPERATIONS
    // =========================================================================

    @Override
    public ProductSkuResponse getSkuById(String skuId) {
        return skuRepository.findById(skuId)
                .map(skuMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("SKU không tồn tại: " + skuId));
    }

    @Override
    public List<ProductSkuResponse> getSkusByIds(List<String> skuIds) {
        return skuRepository.findAllById(skuIds).stream()
                .map(skuMapper::toResponse)
                .toList();
    }

    @Override
    public boolean isInStock(String skuId, int quantity) {
        return skuRepository.findById(skuId)
                .map(sku -> sku.getStockQuantity() >= quantity)
                .orElse(false);
    }

    // =========================================================================
    // 2. STOCK OPERATIONS (Bán hàng / Hủy đơn)
    // =========================================================================

    @Override
    @Transactional
    public void decreaseStock(String skuId, int quantity) {
        // Sử dụng Custom Query để update Atomic trong DB
        int updatedRows = skuRepository.decreaseStock(skuId, quantity);
        if (updatedRows == 0) {
            throw new IllegalArgumentException("Sản phẩm không đủ số lượng tồn kho!");
        }
    }

    @Override
    @Transactional
    public void increaseStock(String skuId, int quantity) {
        ProductSku sku = skuRepository.findById(skuId)
                .orElseThrow(() -> new ResourceNotFoundException("SKU không tồn tại"));

        sku.setStockQuantity(sku.getStockQuantity() + quantity);
        skuRepository.save(sku);
    }

    // =========================================================================
    // 3. ADMIN UPDATES (Tách riêng Price và Stock)
    // =========================================================================

    /**
     * Chỉ cập nhật GIÁ (Price & Original Price)
     */
    @Override
    @Transactional
    public void updatePrice(String skuId, BigDecimal newPrice, BigDecimal newOriginalPrice) {
        ProductSku sku = skuRepository.findById(skuId)
                .orElseThrow(() -> new ResourceNotFoundException("SKU không tồn tại"));

        boolean isChanged = false;
        if (newPrice != null) {
            sku.setPrice(newPrice);
            isChanged = true;
        }
        if (newOriginalPrice != null) {
            sku.setOriginalPrice(newOriginalPrice);
            isChanged = true;
        }

        if (isChanged) {
            skuRepository.save(sku);
            // QUAN TRỌNG: Giá thay đổi -> Phải xóa cache Product cha để User thấy giá mới
            clearParentProductCache(sku.getProduct());
        }
    }

    /**
     * Chỉ cập nhật TỒN KHO (Stock Quantity)
     */
    @Override
    @Transactional
    public void updateStock(String skuId, Integer newStock) {
        ProductSku sku = skuRepository.findById(skuId)
                .orElseThrow(() -> new ResourceNotFoundException("SKU không tồn tại"));

        if (newStock != null && !newStock.equals(sku.getStockQuantity())) {
            sku.setStockQuantity(newStock);
            skuRepository.save(sku);

            // QUAN TRỌNG: Kho thay đổi -> Cũng phải xóa cache Product cha
            clearParentProductCache(sku.getProduct());
        }
    }

    // =========================================================================
    // 4. PRIVATE UTILS
    // =========================================================================

    /**
     * Hàm dùng chung để xóa Cache của Product cha
     * Khi SKU con thay đổi, Product cha (chứa List SKU) sẽ bị cũ dữ liệu -> Cần xóa.
     */
    private void clearParentProductCache(Product product) {
        if (product != null) {
            String slugKey = "product_detail::" + product.getSlug();
            String idKey = "product_detail::" + product.getId();

            redisTemplate.delete(slugKey);
            redisTemplate.delete(idKey);

            log.info("Cleared cache for Parent Product: ID={} | Slug={}", product.getId(), product.getSlug());
        }
    }

}
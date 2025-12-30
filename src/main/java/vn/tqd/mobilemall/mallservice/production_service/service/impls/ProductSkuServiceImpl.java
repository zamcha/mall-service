package vn.tqd.mobilemall.mallservice.production_service.service.impls;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSkuResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductSku;
import vn.tqd.mobilemall.mallservice.production_service.mapper.ProductSkuMapper;
import vn.tqd.mobilemall.mallservice.production_service.repository.ProductSkuRepository;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductSkuService;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ProductSkuServiceImpl implements ProductSkuService {

    private final ProductSkuRepository skuRepository;
    private final ProductSkuMapper productSkuMapper;

    /**
     * Phương thức quan trọng: Trừ kho khi có đơn hàng thành công
     * Được gọi bởi RabbitMQ Consumer hoặc Order Service
     */
    @Override
    @Transactional
    public void decreaseStock(String skuCode, int quantity) {
        // 1. Tìm SKU ID từ Code
        var sku = skuRepository.findBySkuCode(skuCode)
                .orElseThrow(() -> new ResourceNotFoundException("SKU không tồn tại: " + skuCode));

        // 2. Thực hiện trừ kho atomic tại DB
        int updatedRows = skuRepository.decreaseStock(sku.getId(), quantity);

        if (updatedRows == 0) {
            throw new RuntimeException("Hết hàng hoặc lỗi phiên bản dữ liệu (Optimistic Lock) cho SKU: " + skuCode);
        }
    }

    /**
     * Check tồn kho nhanh (Dùng cho API check trước khi đặt hàng)
     */
    @Override
    public boolean isInStock(String skuCode, int quantity) {
        return skuRepository.findBySkuCode(skuCode)
                .map(sku -> sku.getStockQuantity() >= quantity)
                .orElse(false);
    }
    @Override
    @Transactional
    public void updatePrice(String skuId, BigDecimal newPrice, BigDecimal newOriginalPrice) {
        ProductSku sku = skuRepository.findById(skuId)
                .orElseThrow(() -> new ResourceNotFoundException("SKU not found"));

        sku.setPrice(newPrice);
        if(newOriginalPrice != null) {
            sku.setOriginalPrice(newOriginalPrice);
        }
        skuRepository.save(sku);
    }

    @Override
    @Transactional
    public void updateStock(String skuId, Integer newStock) {
        ProductSku sku = skuRepository.findById(skuId)
                .orElseThrow(() -> new ResourceNotFoundException("SKU not found"));

        // Có thể thêm logic: Ghi log lịch sử nhập kho ở đây
        sku.setStockQuantity(newStock);
        skuRepository.save(sku);
    }
    @Override
    public ProductSkuResponse getSkuDtoById(String skuId) {
        ProductSku sku = skuRepository.findById(skuId).orElse(null);
        if (sku == null) return null;

        // Convert Entity -> DTO (Dùng mapper của bên Product)
        return productSkuMapper.toResponse(sku);
    }
}
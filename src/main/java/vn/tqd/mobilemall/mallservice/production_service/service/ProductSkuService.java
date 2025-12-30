package vn.tqd.mobilemall.mallservice.production_service.service;

import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSkuResponse;

import java.math.BigDecimal;

public interface ProductSkuService {
    void decreaseStock(String skuCode, int quantity);
    boolean isInStock(String skuCode, int quantity);
    void updatePrice(String skuId, BigDecimal newPrice, BigDecimal newOriginalPrice);
    void updateStock(String skuId, Integer newStock);
    ProductSkuResponse getSkuDtoById(String skuId);
}

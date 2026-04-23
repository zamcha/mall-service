package vn.tqd.mobilemall.mallservice.production_service.service;

import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSkuResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductSku;

import java.math.BigDecimal;
import java.util.List;

public interface ProductSkuService {

    /**
     * Dùng cho Cart/Order Service lấy thông tin giá/tồn kho mới nhất
     */
    ProductSkuResponse getSkuById(String skuId);

    /**
     * Lấy danh sách SKU theo List ID (Dùng để tính tổng tiền giỏ hàng 1 lần - Bulk Request)
     */
    List<ProductSkuResponse> getSkusByIds(List<String> skuIds);

    /**
     * Kiểm tra tồn kho (Database vật lý)
     */
    boolean isInStock(String skuId, int quantity);

    /**
     * Trừ kho vật lý (Dùng cho sản phẩm thường - Non Flash Sale)
     * Cần xử lý Concurrency (Khóa dòng)
     */
    void decreaseStock(String skuId, int quantity);

    /**
     * Cộng lại kho (Dùng khi hủy đơn)
     */
    void increaseStock(String skuId, int quantity);

    /**
     * Admin cập nhật giá/kho -> Cần xóa Cache Product cha
     */
    void updatePrice(String skuId, BigDecimal newPrice, BigDecimal newOriginalPrice);

    void updateStock(String skuId, Integer newStock);

}
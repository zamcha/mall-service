package vn.tqd.mobilemall.mallservice.promotion_service.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class FlashSaleItemResponse {
    private String id;           // UUID của item trong bảng flash_sale_items
    private String productSkuId; // SKU sản phẩm

    private BigDecimal originalPrice; // Giá gốc
    private BigDecimal salePrice;     // Giá sale

    private Integer totalQuantity;    // Tổng suất bán
    private Integer soldQuantity;     // Đã bán

    // Trường tính toán thêm (cho Frontend hiển thị thanh tiến trình)
    private Integer availableQuantity; // Còn lại bao nhiêu
}

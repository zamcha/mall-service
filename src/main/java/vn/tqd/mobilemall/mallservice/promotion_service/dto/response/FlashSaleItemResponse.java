package vn.tqd.mobilemall.mallservice.promotion_service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlashSaleItemResponse implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private String id;           // UUID của item trong bảng flash_sale_items
    private String productSkuId; // SKU sản phẩm
    private BigDecimal originalPrice; // Giá gốc
    private BigDecimal salePrice;     // Giá sale
    private String productName;
    private String productSlug;
    private String thumbnailUrl;
    private String brandName;
    private String categoryName;
    private String skuCode;
    private Integer totalQuantity;    // Tổng suất bán
    private Integer soldQuantity;     // Đã bán

    // Trường tính toán thêm (cho Frontend hiển thị thanh tiến trình)
    private Integer availableQuantity; // Còn lại bao nhiêu
}

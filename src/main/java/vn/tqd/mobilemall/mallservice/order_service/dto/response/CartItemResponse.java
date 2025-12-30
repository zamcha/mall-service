package vn.tqd.mobilemall.mallservice.order_service.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class CartItemResponse {
    private Long id;            // Item ID
    private String skuId;
    private Integer quantity;
    private Boolean isSelected;

    // Các thông tin này sẽ được Service lấy từ ProductService để điền vào
    private String productName;
    private String thumbnailUrl;
    private BigDecimal price;       // Giá hiện tại của sản phẩm
    private BigDecimal subTotal;    // Thành tiền (price * quantity)
    private String skuDescription;  // VD: "Màu Đen, 256GB"
}
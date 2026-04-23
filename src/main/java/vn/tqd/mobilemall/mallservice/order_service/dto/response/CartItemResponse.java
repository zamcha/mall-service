package vn.tqd.mobilemall.mallservice.order_service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemResponse implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    private Long id;
    private String slug;// Item ID
    private String skuId;
    private Integer quantity;
    private Boolean isSelected;

    // Các thông tin này sẽ được Service lấy từ ProductService để điền vào
    private String productName;
    private String thumbnailUrl;
    private BigDecimal price;       // Giá hiện tại của sản phẩm
    private BigDecimal subTotal;    // Thành tiền (price * quantity)
    private String skuDescription;  // VD: "Màu Đen, 256GB"
    private BigDecimal originalPrice; // Giá gốc (để gạch ngang)

    // --- Bổ sung ---
    private boolean isFlashSale;      // Có đang Flash Sale không?
    private String flashSaleId;       // ID đợt Flash Sale (nếu cần)
    private Integer stockQuantity;    // Tồn kho thực tế (để validate max qty)
}
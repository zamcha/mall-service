package vn.tqd.mobilemall.mallservice.order_service.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class CartResponse {
    private String id; // Cart ID
    private List<CartItemResponse> items;

    // Thông tin tổng hợp
    private Integer totalQuantity; // Tổng số lượng sản phẩm ĐƯỢC CHỌN
    private BigDecimal totalPrice; // Tổng tiền tạm tính
}
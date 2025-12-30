package vn.tqd.mobilemall.mallservice.order_service.dto.response;

import lombok.Builder;
import lombok.Data;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.OrderStatus;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.PaymentMethod;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class OrderResponse {
    private String id;
    private String orderCode;
    private BigDecimal originalAmount; // Tổng tiền hàng (Chưa giảm)
    private BigDecimal discountAmount; // Số tiền được giảm
    private BigDecimal finalAmount;    // Số tiền khách phải trả (Sau khi trừ KM)
    private String voucherCode;        // Mã voucher đã dùng (để hiện thị lại cho khách)
    private BigDecimal totalAmount;
    private OrderStatus status;
    private PaymentMethod paymentMethod;
    private Map<String, Object> receiverInfo;
    private String note;
    private LocalDateTime createdAt;

    private List<OrderItemResponse> items;
}
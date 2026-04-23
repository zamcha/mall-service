package vn.tqd.mobilemall.mallservice.payment_service.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentProcessResponse implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private String paymentUrl; // Nếu là Banking -> Trả về Link chuyển hướng sang trang thanh toán
    private String message;
}
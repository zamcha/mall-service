package vn.tqd.mobilemall.mallservice.payment_service.dto.request;

import lombok.Data;

@Data
public class PaymentProcessRequest {
    private String orderId;
    // Có thể thêm bankCode nếu dùng VNPAY (VD: NCB, VCB...)
}
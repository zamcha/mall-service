package vn.tqd.mobilemall.mallservice.payment_service.dto.request;

import lombok.Data;

@Data
public class PaymentProcessRequest implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    private String orderId;
    // Có thể thêm bankCode nếu dùng VNPAY (VD: NCB, VCB...)
    private String bankCode;
}
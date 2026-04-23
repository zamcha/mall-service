package vn.tqd.mobilemall.mallservice.order_service.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.PaymentMethod;


import java.io.Serializable;
import java.util.Map;

@Data
public class PlaceOrderRequest implements Serializable {
    private static final long serialVersionUID = 1L;
    @NotNull(message = "Phương thức thanh toán là bắt buộc")
    private PaymentMethod paymentMethod;

    private String voucherCode;

    @NotNull(message = "Thông tin nhận hàng là bắt buộc")
    private Map<String, Object> receiverInfo; // Chứa: tên, sđt, địa chỉ...

    private String note; // Lời nhắn cho shop
}
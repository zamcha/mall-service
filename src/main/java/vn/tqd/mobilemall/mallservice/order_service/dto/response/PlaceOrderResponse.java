package vn.tqd.mobilemall.mallservice.order_service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlaceOrderResponse implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    private String paymentUrl; // URL thanh toán (Nếu là VNPAY), null nếu là COD
    private String message;
}
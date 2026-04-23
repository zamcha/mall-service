package vn.tqd.mobilemall.mallservice.payment_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCacheData implements Serializable {
    private String orderId;
    private String userId;
    private String email;
}
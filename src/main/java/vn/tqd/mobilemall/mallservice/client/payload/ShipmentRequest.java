package vn.tqd.mobilemall.mallservice.client.payload;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentRequest implements Serializable {
    private static final long serialVersionUID = 1L;
    private String orderId;
    private String userId;
    private BigDecimal codAmount;          // Tiền thu hộ
    private Map<String, Object> receiverInfo; // Địa chỉ nhận hàng
    private String note;
}
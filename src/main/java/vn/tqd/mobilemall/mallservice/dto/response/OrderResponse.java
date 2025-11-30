package vn.tqd.mobilemall.mallservice.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class OrderResponse {
    private Integer orderId;
    private String orderSn;       // Mã đơn hàng (để user tra cứu)
    private Integer totalAmount;
    private String status;        // Trả về String ("PENDING") thay vì số 0, 1 cho Frontend dễ hiểu
    private String receiverName;
    private String receiverAddress;
    private LocalDateTime createdAt;
}

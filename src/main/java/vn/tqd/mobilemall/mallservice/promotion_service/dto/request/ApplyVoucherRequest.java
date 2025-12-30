package vn.tqd.mobilemall.mallservice.promotion_service.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class ApplyVoucherRequest {
    @NotBlank
    private String code;

    @NotNull
    @Min(0)
    private BigDecimal orderTotal; // Tổng tiền đơn hàng hiện tại
}
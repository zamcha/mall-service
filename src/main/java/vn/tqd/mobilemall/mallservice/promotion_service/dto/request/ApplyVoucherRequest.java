package vn.tqd.mobilemall.mallservice.promotion_service.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplyVoucherRequest implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    @NotBlank
    private String code;

    @NotNull
    @Min(0)
    private BigDecimal orderTotal; // Tổng tiền đơn hàng hiện tại
}
package vn.tqd.mobilemall.mallservice.production_service.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SkuPriceRequest {
    @NotNull
    @Min(0)
    private BigDecimal price;
    private BigDecimal originalPrice;
}
package vn.tqd.mobilemall.mallservice.production_service.dto.request;

import jakarta.validation.constraints.DecimalMin;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class SkuPriceRequest {
    @DecimalMin(value = "0.0", message = "Giá bán không được âm")
    private BigDecimal price; // Giá bán ra

    @DecimalMin(value = "0.0", message = "Giá gốc không được âm")
    private BigDecimal originalPrice; // Giá thị trường/Giá nhập
}
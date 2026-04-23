package vn.tqd.mobilemall.mallservice.order_service.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AddToCartRequest implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    @NotBlank(message = "SKU ID không được để trống")
    private String skuId;

    @NotNull(message = "Số lượng không được để trống")
    @Min(value = 1, message = "Số lượng phải lớn hơn 0")
    private Integer quantity;
}
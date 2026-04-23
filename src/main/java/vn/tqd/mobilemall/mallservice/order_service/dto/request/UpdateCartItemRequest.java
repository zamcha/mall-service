package vn.tqd.mobilemall.mallservice.order_service.dto.request;

import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class UpdateCartItemRequest implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    @Min(value = 1, message = "Số lượng phải lớn hơn 0")
    private Integer quantity;

    private Boolean isSelected; // User tick vào checkbox mua hay không
}
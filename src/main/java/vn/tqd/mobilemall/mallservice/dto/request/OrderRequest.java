package vn.tqd.mobilemall.mallservice.dto.request;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

@Data
public class OrderRequest {



    @NotBlank(message = "Tên người nhận không được để trống")
    private String receiverName;

    @NotBlank(message = "SĐT không được để trống")
    private String receiverPhone;

    @NotBlank(message = "Địa chỉ không được để trống")
    private String receiverAddress;

    private String note;

    @NotEmpty(message = "Đơn hàng phải có ít nhất 1 sản phẩm")
    private List<OrderItemRequest> items;
}

package vn.tqd.mobilemall.mallservice.production_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CategoryRequest {
    @NotBlank(message = "Tên danh mục không được để trống")
    private String name;

    // ID danh mục cha (nếu là danh mục con)
    private String parentId;

    private Boolean isActive = true;
}
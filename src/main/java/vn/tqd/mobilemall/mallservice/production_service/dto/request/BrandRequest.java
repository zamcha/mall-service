package vn.tqd.mobilemall.mallservice.production_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BrandRequest implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    @NotBlank(message = "Tên thương hiệu không được trống")
    private String name;

    private String logoUrl;

    private String description;
}
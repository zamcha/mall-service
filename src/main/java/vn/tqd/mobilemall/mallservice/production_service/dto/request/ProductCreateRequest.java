package vn.tqd.mobilemall.mallservice.production_service.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class ProductCreateRequest implements java.io.Serializable{
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "Tên sản phẩm không được để trống")
    private String name;

    @NotBlank(message = "Category ID là bắt buộc")
    private String categoryId;

    @NotBlank(message = "Brand ID là bắt buộc")
    private String brandId;

    private String description;

    // URL ảnh thumbnail chính
    private String thumbnailUrl;

    // Danh sách các phiên bản (SKU)
    @NotEmpty(message = "Phải có ít nhất một phiên bản sản phẩm (SKU)")
    @Valid // Validate các phần tử bên trong list
    private List<SkuRequest> skus;

    // Danh sách ảnh phụ (Album)
    private List<String> imageUrls;

    // --- Inner Class cho SKU Request ---
    @Data
    public static class SkuRequest {

        @NotBlank(message = "Mã SKU không được để trống")
        private String skuCode; // VD: IP15-TITAN-256

        @NotNull(message = "Giá bán là bắt buộc")
        @Min(value = 0, message = "Giá bán không được âm")
        private BigDecimal price;

        private BigDecimal originalPrice;

        @Min(value = 0, message = "Tồn kho không được âm")
        private Integer stockQuantity;

        // Map này nhận JSON từ FE: {"color": "Titan", "storage": "256GB"}
        @NotNull(message = "Thông số kỹ thuật là bắt buộc")
        private Map<String, Object> specs;

        private String imageUrl; // Ảnh riêng cho SKU này (nếu có)
    }
}

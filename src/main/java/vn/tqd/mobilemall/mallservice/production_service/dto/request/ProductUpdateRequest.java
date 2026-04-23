package vn.tqd.mobilemall.mallservice.production_service.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class ProductUpdateRequest implements java.io.Serializable{
    private static final long serialVersionUID = 1L;

    // Không cần validation @NotBlank quá gắt gao nếu bạn cho phép update từng phần (PATCH).
    // Nhưng nếu là form Admin "Lưu thay đổi" (PUT), nên validate đầy đủ.

    private String name;

    private String categoryId;

    private String brandId;

    private String description;

    private String thumbnailUrl;

    private Boolean isSoldOut;

    private Boolean isActive;

    // --- QUAN TRỌNG: Danh sách SKU cần xử lý logic Thêm/Sửa/Xóa ---
    @Valid
    private List<SkuUpdateRequest> skus;

    private List<String> imageUrls;

    // --- Inner Class cho SKU Update ---
    @Data
    public static class SkuUpdateRequest {

        // Nếu id = null hoặc rỗng -> Coi là THÊM MỚI SKU vào sản phẩm cũ
        // Nếu id có giá trị -> Coi là CẬP NHẬT SKU đó
        private String id;

        private String skuCode;

        @Min(value = 0)
        private BigDecimal price;

        private BigDecimal originalPrice;

        @Min(value = 0)
        private Integer stockQuantity;

        private Map<String, Object> specs;

        private String imageUrl;

        // Cờ đánh dấu xóa. Nếu Frontend gửi true -> Backend sẽ xóa SKU này khỏi DB
        private Boolean isDeleted = false;

        // Optimistic Locking: Version hiện tại của SKU mà Frontend đang nhìn thấy
        // Nếu Backend thấy version này thấp hơn version trong DB -> Báo lỗi "Dữ liệu đã thay đổi"
        private Integer version;
    }
}
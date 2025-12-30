package vn.tqd.mobilemall.mallservice.production_service.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ProductDetailResponse {
    private String id;
    private String name;
    private String slug;
    private String description;
    private String thumbnailUrl;
    private Boolean isSoldOut;
    private Boolean isActive;

    // Thay vì chỉ trả về ID, ta trả về object nhỏ gọn để FE hiển thị tên luôn
    private BrandResponse brand;

    private String categoryName;
    private String categorySlug;

    // Danh sách SKU để khách chọn màu/size
    private List<ProductSkuResponse> skus;

    // Danh sách ảnh album
    private List<String> images;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
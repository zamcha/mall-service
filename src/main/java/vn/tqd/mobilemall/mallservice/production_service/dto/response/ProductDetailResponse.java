package vn.tqd.mobilemall.mallservice.production_service.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailResponse implements Serializable {
    private static final long serialVersionUID = 1L;
    private String id;
    private String name;
    private String slug;
    private String description;
    private String thumbnailUrl;
    private Boolean isSoldOut;
    private Boolean isActive;

    private BrandResponse brand;

    private String categoryName;
    private String categorySlug;

    private List<ProductSkuResponse> skus;

    private List<String> images;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateAt;
}

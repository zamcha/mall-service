package vn.tqd.mobilemall.mallservice.production_service.dto.response;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class CategoryResponse {
    private String id;
    private String name;
    private String slug;
    private String parentId;
    private Integer level;
    private List<CategoryResponse> children; // Để hiển thị cây
}
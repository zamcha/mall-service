package vn.tqd.mobilemall.mallservice.production_service.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BrandResponse {
    private String id;
    private String name;
    private String logoUrl;
    private String description;
}
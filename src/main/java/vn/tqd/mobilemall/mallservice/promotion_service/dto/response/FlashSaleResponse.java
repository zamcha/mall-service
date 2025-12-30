package vn.tqd.mobilemall.mallservice.promotion_service.dto.response;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class FlashSaleResponse {
    private String id;   // UUID của phiên
    private String name;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Boolean isActive;

    // Danh sách các sản phẩm trong phiên này
    private List<FlashSaleItemResponse> items;
}
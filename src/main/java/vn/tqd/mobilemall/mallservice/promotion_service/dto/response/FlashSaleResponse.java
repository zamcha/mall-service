package vn.tqd.mobilemall.mallservice.promotion_service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlashSaleResponse implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private String id;   // UUID của phiên

    private String name;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Boolean isActive;

    // Danh sách các sản phẩm trong phiên này
    private List<FlashSaleItemResponse> items;
}
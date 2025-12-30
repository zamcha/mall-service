package vn.tqd.mobilemall.mallservice.promotion_service.dto.request;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreateFlashSaleRequest {
    private String name;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
}

package vn.tqd.mobilemall.mallservice.promotion_service.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateFlashSaleRequest implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    private String name;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
}

package vn.tqd.mobilemall.mallservice.promotion_service.dto.response;

import lombok.Builder;
import lombok.Data;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.enums.DiscountType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class VoucherResponse {
    private String id;
    private String code;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal maxDiscountAmount;
    private BigDecimal minOrderValue;
    private Integer usageLimit;
    private Integer usageCount;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Boolean isActive;
}
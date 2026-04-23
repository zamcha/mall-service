package vn.tqd.mobilemall.mallservice.promotion_service.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.enums.DiscountType;


import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateVoucherRequest implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    @NotBlank(message = "Mã voucher không được để trống")
    private String code;

    @NotNull(message = "Loại giảm giá là bắt buộc")
    private DiscountType discountType;

    @NotNull(message = "Giá trị giảm là bắt buộc")
    @Min(value = 0)
    private BigDecimal discountValue;

    private BigDecimal maxDiscountAmount; // Optional (cho %)

    @Min(value = 0)
    private BigDecimal minOrderValue;

    @Min(value = 1)
    private Integer usageLimit; // Tổng số lượng

    @Min(value = 1)
    private Integer limitPerUser;

    @NotNull
    private LocalDateTime startDate;

    @NotNull
    @Future(message = "Ngày kết thúc phải ở tương lai")
    private LocalDateTime endDate;
}
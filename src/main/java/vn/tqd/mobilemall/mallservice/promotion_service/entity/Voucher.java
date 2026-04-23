package vn.tqd.mobilemall.mallservice.promotion_service.entity;

import jakarta.persistence.*;
import lombok.*;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.enums.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "vouchers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Voucher implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.UUID) // Tự sinh UUID
    @Column(name = "voucher_id")
    private String voucherId;

    @Column(unique = true, nullable = false)
    private String code;

    @Enumerated(EnumType.STRING)
    private DiscountType discountType;

    private BigDecimal discountValue;     // 10 (nếu là %) hoặc 50000 (nếu là tiền)
    private BigDecimal maxDiscountAmount; // Chỉ dùng nếu là %
    private BigDecimal minOrderValue;

    private Integer usageLimit; // Tổng cung (VD: 100 cái)
    private Integer usageCount; // Đã dùng (VD: 5 cái)
    private Integer limitPerUser;

    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Boolean isActive;
}
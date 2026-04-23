package vn.tqd.mobilemall.mallservice.promotion_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "voucher_usages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VoucherUsage implements java.io.Serializable{
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID) // Tự sinh UUID
    @Column(name = "usage_id")
    private String usageId;

    // Lưu ID của voucher.
    // Ở đây mình lưu ID trực tiếp thay vì @ManyToOne object để insert nhanh gọn
    // và khớp với code ServiceImpl đã gửi ở bài trước.
    @Column(name = "voucher_id", nullable = false)
    private String voucherId;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "order_id", nullable = false)
    private String orderId;

    @Column(name = "discount_amount", nullable = false)
    private BigDecimal discountAmount; // Số tiền thực tế đã được giảm

    @Column(name = "used_at")
    @Builder.Default
    private LocalDateTime usedAt = LocalDateTime.now();
}
package vn.tqd.mobilemall.mallservice.payment_service.entity;

import jakarta.persistence.*;
import lombok.*;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.PaymentMethod;
import vn.tqd.mobilemall.mallservice.utils.BaseEntity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment_transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransaction implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "order_id", nullable = false)
    private String orderId;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false)
    private PaymentMethod paymentMethod;

    // Các trường dành riêng cho VNPAY / Banking
    @Column(name = "reference_number")
    private String referenceNumber; // Mã tham chiếu (vnp_TxnRef)

    @Column(name = "bank_code")
    private String bankCode;        // Mã ngân hàng (NCB, VCB...)

    @Column(name = "transaction_no")
    private String transactionNo;   // Mã giao dịch phía VNPAY

    @Column(name = "card_type")
    private String cardType;

    @Column(name = "status")
    private String status;          // SUCCESS, FAILED, PENDING

    @Column(name = "message")
    private String message;         // Nội dung lỗi hoặc ghi chú

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
package vn.tqd.mobilemall.mallservice.order_service.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.OrderStatus;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.PaymentMethod;
import vn.tqd.mobilemall.mallservice.utils.BaseEntity;
import vn.tqd.mobilemall.mallservice.utils.JsonMapConverter;


import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "orders") // Lưu ý: 'orders' đôi khi là từ khóa SQL, nhưng JPA xử lý được.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Order extends BaseEntity implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "order_id")
    private String id;

    @Column(name = "order_code", unique = true)
    private String orderCode; // Mã đơn hàng (VD: #ORD-12345)

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "total_amount", nullable = false)
    private BigDecimal totalAmount;

    @Column(name = "original_amount")
    private BigDecimal originalAmount; // Giá gốc (Tổng tiền hàng)

    @Column(name = "discount_amount")
    private BigDecimal discountAmount; // Tiền được giảm (Lấy từ VoucherService về)

    @Column(name = "final_amount")
    private BigDecimal finalAmount;    // Giá chốt (Original - Discount)

    @Column(name = "voucher_code")
    private String voucherCode;        // Lưu lại mã đã dùng
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private PaymentMethod paymentMethod;

    // Sử dụng Converter để lưu JSON thông tin người nhận
    @Convert(converter = JsonMapConverter.class)
    @Column(name = "receiver_info", columnDefinition = "json")
    private Map<String, Object> receiverInfo;

    @Column(name = "note")
    private String note;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @Builder.Default
    private List<OrderItem> orderItems = new ArrayList<>();
}
package vn.tqd.mobilemall.mallservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "user_id", nullable = false)
    private Integer userId;

    @Column(name = "order_sn", unique = true)
    private String orderSn;

    @Column(name = "total_amount")
    private Integer totalAmount;

    // --- Thông tin người nhận ---
    @Column(name = "receiver_name")
    private String receiverName;

    @Column(name = "receiver_phone")
    private String receiverPhone;

    @Column(name = "receiver_address", nullable = false)
    private String receiverAddress;

    // Trạng thái đơn hàng (0: Pending, 1: Paid, 2: Shipping...)
    // Bạn có thể map sang Enum nếu muốn code đẹp hơn
    @Column(columnDefinition = "int default 0")
    private Integer status;

    private String note;

    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // --- Mối quan hệ với OrderItem ---
    // cascade = CascadeType.ALL: Khi lưu Order, tự động lưu luôn các OrderItem bên trong
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items;

}

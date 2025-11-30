package vn.tqd.mobilemall.mallservice.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "order_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Mối quan hệ ngược về Order
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @Column(name = "product_id", nullable = false)
    private Integer productId;

    @Column(name = "product_name")
    private String productName;

    // QUAN TRỌNG: Lưu giá lúc mua.
    // Dù sau này Product gốc có tăng giá thì giá trong đơn hàng cũ không đổi.
    @Column(name = "product_price")
    private Integer productPrice;

    private Integer quantity;
}

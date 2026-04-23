package vn.tqd.mobilemall.mallservice.order_service.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import vn.tqd.mobilemall.mallservice.utils.BaseEntity;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "cart_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class CartItem implements Serializable {
    private static final long serialVersionUID = 1L;
    // Lưu ý: CartItem không cần extends BaseEntity vì bảng này dùng item_id tự tăng và có added_at riêng

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "item_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @Column(name = "sku_id", nullable = false)
    private String skuId;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "is_selected")
    private Boolean isSelected; // Checkbox chọn mua

    @Column(name = "added_at")
    private LocalDateTime addedAt;

    @PrePersist
    public void prePersist() {
        if (this.addedAt == null) this.addedAt = LocalDateTime.now();
        if (this.isSelected == null) this.isSelected = false; // Mặc định là chọn
    }
}
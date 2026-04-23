package vn.tqd.mobilemall.mallservice.promotion_service.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "flash_sale_items")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlashSaleItem implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.UUID) // Tự sinh UUID
    private String id; // Đổi Long -> String

    // Link tới phiên nào
    @ManyToOne
    @JoinColumn(name = "flash_sale_id")
    @JsonIgnore // Tránh vòng lặp khi serialize
    private FlashSale flashSale;

    private String productSkuId;     // ID SKU sản phẩm (quan trọng)
    private BigDecimal originalPrice;// Giá gốc (lúc thêm vào)
    private BigDecimal salePrice;    // Giá Flash Sale (phải rẻ hơn gốc)

    private Integer totalQuantity;   // Tổng suất bán trong Flash Sale
    private Integer soldQuantity;    // Số lượng đã bán
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

package vn.tqd.mobilemall.mallservice.production_service.entity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import vn.tqd.mobilemall.mallservice.utils.BaseEntity;
import vn.tqd.mobilemall.mallservice.utils.JsonMapConverter;

import java.math.BigDecimal;
import java.util.Map;

@Entity
@Table(name = "product_skus", indexes = {
        @Index(name = "idx_product_id", columnList = "product_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class ProductSku extends BaseEntity {

    @Id
    @Column(name = "sku_id")
    private String id;

    @Column(name = "sku_code", nullable = false, unique = true)
    private String skuCode;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(name = "original_price")
    private BigDecimal originalPrice;

    @Column(name = "stock_quantity")
    private Integer stockQuantity;

    // Sử dụng Converter để map JSON MySQL <-> Map Java
    @Convert(converter = JsonMapConverter.class)
    @Column(name = "specs", columnDefinition = "json")
    private Map<String, Object> specs;
    // Ví dụ data: {"color": "Titan", "ram": "8GB"}

    @Column(name = "image_url")
    private String imageUrl;

    // Optimistic Locking: Tự động check version khi update
    @Version
    private Integer version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
}

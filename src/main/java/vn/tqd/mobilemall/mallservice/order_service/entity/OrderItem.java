package vn.tqd.mobilemall.mallservice.order_service.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import vn.tqd.mobilemall.mallservice.utils.JsonMapConverter;


import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

@Entity
@Table(name = "order_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class OrderItem implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "item_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "sku_id", nullable = false)
    private String skuId;
    @Column(name = "flash_sale_item_id")
    private String flashSaleItemId; // Lưu ID của suất Flash Sale đã dùng

    @Column(name = "product_name", nullable = false)
    private String productName; // Snapshot tên SP

    @Convert(converter = JsonMapConverter.class)
    @Column(name = "sku_info", columnDefinition = "json")
    private Map<String, Object> skuInfo; // Snapshot cấu hình (Color, Ram...)

    @Column(name = "thumbnail_url")
    private String thumbnailUrl; // Snapshot ảnh

    @Column(name = "price", nullable = false)
    private BigDecimal price; // Snapshot giá lúc mua

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "sub_total", nullable = false)
    private BigDecimal subTotal;
}
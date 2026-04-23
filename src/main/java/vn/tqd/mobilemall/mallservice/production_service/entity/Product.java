package vn.tqd.mobilemall.mallservice.production_service.entity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import vn.tqd.mobilemall.mallservice.utils.BaseEntity;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products",indexes = {
        @Index(name = "idx_category_active", columnList = "category_id,is_active"),
        @Index(name = "idx_brand_active", columnList = "brand_id,is_active")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Product extends BaseEntity {

    @Id
    @Column(name = "product_id")
    private String id; // Lưu ý: Nên tự generate UUID ở Service hoặc dùng @GeneratedValue(strategy = UUID)

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(columnDefinition = "LONGTEXT")
    private String description;

    @Column(name = "thumbnail_url")
    private String thumbnailUrl;

    @Column(name = "is_sold_out")
    @Builder.Default
    private Boolean isSoldOut = false;

    @Column(name = "is_deleted")
    @Builder.Default
    private Boolean isDeleted = false;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    // Quan hệ Many-to-One với Category
    // FetchType.LAZY rất quan trọng để không query Category khi chỉ cần Product
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    // Quan hệ One-to-Many với SKU
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ProductSku> skus = new ArrayList<>();
    // 2. BỔ SUNG: Quan hệ với ProductImage (Album ảnh chi tiết)
    // orphanRemoval = true: Khi xóa ảnh khỏi list này, Hibernate sẽ xóa luôn record trong DB
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ProductImage> images = new ArrayList<>();
}

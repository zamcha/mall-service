package vn.tqd.mobilemall.mallservice.production_service.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import vn.tqd.mobilemall.mallservice.utils.BaseEntity;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "brands")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Brand extends BaseEntity {

    @Id
    @Column(name = "brand_id")
    private String id; // UUID string

    @Column(nullable = false)
    private String name;

    @Column(name = "logo_url")
    private String logoUrl;

    @Column(columnDefinition = "TEXT")
    private String description;

    // Quan hệ One-to-Many: Một hãng có nhiều sản phẩm
    // Lưu ý: FetchType.LAZY để tránh load hàng nghìn sản phẩm khi chỉ cần thông tin hãng
    @OneToMany(mappedBy = "brand", fetch = FetchType.LAZY)
    private List<Product> products = new ArrayList<>();
}

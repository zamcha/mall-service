package vn.tqd.mobilemall.mallservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "productions")
@Data // Tự sinh Getter, Setter, toString...
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Production {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String name;

    // Luôn dùng BigDecimal cho tiền tệ để tính toán chính xác
    @Column(nullable = false)
    private Integer price;

    @Column(columnDefinition = "int default 0")
    private Integer stock;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

}
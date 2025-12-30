package vn.tqd.mobilemall.mallservice.production_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductSku;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductSkuRepository extends JpaRepository<ProductSku, String> {

    // Tìm SKU theo mã (để check trùng hoặc tìm nhanh khi quét barcode)
    Optional<ProductSku> findBySkuCode(String skuCode);

    // Lấy danh sách SKU của 1 sản phẩm
    List<ProductSku> findByProductId(String productId);

    // Check trùng mã SKU
    boolean existsBySkuCode(String skuCode);

    // API trừ kho (Dùng khi xử lý RabbitMQ Consumer đồng bộ xuống DB)
    // Trả về số dòng update được (1 là thành công, 0 là thất bại do hết hàng hoặc sai version)
    @Modifying
    @Query("UPDATE ProductSku s SET s.stockQuantity = s.stockQuantity - :quantity, s.version = s.version + 1 " +
            "WHERE s.id = :skuId AND s.stockQuantity >= :quantity")
    int decreaseStock(@Param("skuId") String skuId, @Param("quantity") int quantity);
}

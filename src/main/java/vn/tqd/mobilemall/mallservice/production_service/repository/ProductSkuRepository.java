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

    // Custom query update nguyên tử (Atomic Update)
    // Trả về số dòng update thành công (1 là thành công, 0 là thất bại do hết hàng)
    @Modifying
    @Query("UPDATE ProductSku s SET s.stockQuantity = s.stockQuantity - :quantity " +
            "WHERE s.id = :skuId AND s.stockQuantity >= :quantity")
    int decreaseStock(@Param("skuId") String skuId, @Param("quantity") int quantity);
    // Query nhẹ để lấy tồn kho hiện tại
    @Query("SELECT s.stockQuantity FROM ProductSku s WHERE s.id = :skuId")
    Integer getStockQuantity(@Param("skuId") String skuId);
}

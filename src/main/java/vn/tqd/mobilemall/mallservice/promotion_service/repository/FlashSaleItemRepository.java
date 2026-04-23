package vn.tqd.mobilemall.mallservice.promotion_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSaleItem;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface FlashSaleItemRepository extends JpaRepository<FlashSaleItem,String> {
    boolean existsByFlashSaleIdAndProductSkuId(String flashSaleId, String productSkuId);
    @Query("SELECT i FROM FlashSaleItem i " +
            "WHERE i.productSkuId = :skuId " +
            "AND i.flashSale.isActive = true " +
            "AND i.flashSale.startDate <= CURRENT_TIMESTAMP " +
            "AND i.flashSale.endDate >= CURRENT_TIMESTAMP")
    Optional<FlashSaleItem> findActiveItemBySkuId(@Param("skuId") String skuId);
    @Query("SELECT i FROM FlashSaleItem i " +
            "WHERE i.flashSale.isActive = true AND i.flashSale.endDate > :now")
    List<FlashSaleItem> findAllActiveFlashSaleItems(LocalDateTime now);
}

package vn.tqd.mobilemall.mallservice.promotion_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSale;

import java.time.LocalDateTime;
import java.util.List;

public interface FlashSaleRepository extends JpaRepository<FlashSale, String> {
    // Tìm các phiên đang Active và thời gian kết thúc phải sau thời điểm hiện tại (chưa hết hạn)
    List<FlashSale> findAllByIsActiveTrueAndEndDateAfterOrderByStartDateAsc(LocalDateTime now);

}

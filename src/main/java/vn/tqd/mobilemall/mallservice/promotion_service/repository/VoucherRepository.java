package vn.tqd.mobilemall.mallservice.promotion_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.Voucher;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface VoucherRepository extends JpaRepository<Voucher, String> {

    // Tìm voucher theo mã code
    Optional<Voucher> findByCode(String code);

    // Kiểm tra mã đã tồn tại chưa (khi tạo mới)
    boolean existsByCode(String code);

    // Lấy danh sách voucher còn hạn sử dụng để hiển thị cho khách
    // Logic: isActive = true AND startDate <= now AND endDate >= now
    List<Voucher> findByIsActiveTrueAndStartDateBeforeAndEndDateAfter(LocalDateTime now1, LocalDateTime now2);
}
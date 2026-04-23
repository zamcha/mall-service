package vn.tqd.mobilemall.mallservice.promotion_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.Voucher;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface VoucherRepository extends JpaRepository<Voucher, String> {

    // 1. Tìm voucher theo mã code
    Optional<Voucher> findByCode(String code);

    // 2. Kiểm tra mã đã tồn tại chưa (khi tạo mới)
    boolean existsByCode(String code);

    // 3. Lấy danh sách voucher ĐANG DIỄN RA (để hiển thị cho khách xem)
    // Logic: Đang Active AND Ngày bắt đầu < Hiện tại AND Ngày kết thúc > Hiện tại
    List<Voucher> findByIsActiveTrueAndStartDateBeforeAndEndDateAfter(LocalDateTime now1, LocalDateTime now2);

    // 4. [QUAN TRỌNG] Hàm dùng cho Cache Warming & Auto Recovery
    // Logic: Lấy tất cả voucher Active và CHƯA HẾT HẠN (bao gồm cả voucher sắp diễn ra)
    // Để nạp sẵn vào Redis, chuẩn bị cho việc sử dụng.
    @Query("SELECT v FROM Voucher v WHERE v.isActive = true AND v.endDate > :now")
    List<Voucher> findAllActiveVouchers(LocalDateTime now);
}
package vn.tqd.mobilemall.mallservice.order_service.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.order_service.entity.Order;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.OrderStatus;
import vn.tqd.mobilemall.mallservice.payment_service.entity.PaymentTransaction;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {
    // Tìm đơn hàng theo mã code (cho khách tra cứu)
    Optional<Order> findByOrderCode(String orderCode);

    // Lịch sử mua hàng của user
    @Query("SELECT o FROM Order o WHERE o.userId = :userId AND (:status IS NULL OR o.status = :status)")
    Page<Order> findByUserIdAndStatus(
            @Param("userId") String userId,
            @Param("status") OrderStatus status,
            Pageable pageable
    );
    // Tìm các đơn hàng đang chờ thanh toán và được tạo trước thời điểm 'time'
    List<Order> findByStatusAndCreatedAtBefore(OrderStatus status, LocalDateTime time);
    // Tìm đơn hàng của 1 user cụ thể (đã có)


    // --- THÊM MỚI: Tìm theo trạng thái (Dùng cho Admin lọc) ---
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);
    // Lấy danh sách userId đã dùng Voucher (Trừ đơn hủy)
    @Query("SELECT DISTINCT o.userId FROM Order o " +
            "WHERE o.voucherCode = :code " +
            "AND o.status <> 'CANCELLED'")
    List<String> findUserIdsByVoucherCode(@Param("code") String code);
    Page<Order> findByOrderCode(String orderCode, Pageable pageable);
}
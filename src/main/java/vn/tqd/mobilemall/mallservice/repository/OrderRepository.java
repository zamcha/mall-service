package vn.tqd.mobilemall.mallservice.repository;

import vn.tqd.mobilemall.mallservice.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Integer> {

    // Tìm đơn hàng cụ thể bằng mã OrderSN
    Optional<Order> findByOrderSn(String orderSn);

    // Lấy TOÀN BỘ đơn hàng của 1 user
    List<Order> findByUserId(Long userId);

    // Lấy TOÀN BỘ đơn hàng theo trạng thái (VD: Lấy hết đơn đang Pending)
    List<Order> findByStatus(Integer status);

    // Kiểm tra tồn tại
    boolean existsByOrderSn(String orderSn);
}
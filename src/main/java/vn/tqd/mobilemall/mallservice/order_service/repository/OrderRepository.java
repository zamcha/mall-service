package vn.tqd.mobilemall.mallservice.order_service.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.order_service.entity.Order;

import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {
    // Tìm đơn hàng theo mã code (cho khách tra cứu)
    Optional<Order> findByOrderCode(String orderCode);

    // Lịch sử mua hàng của user
    Page<Order> findByUserId(String userId, Pageable pageable);
}
package vn.tqd.mobilemall.mallservice.order_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.order_service.entity.OrderItem;

import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // 1. Tìm tất cả chi tiết của một đơn hàng cụ thể
    List<OrderItem> findByOrderId(String orderId);

    // 2. Tìm tất cả đơn mua của một mã SKU cụ thể (Dùng để tính tổng số lượng đã bán)
    List<OrderItem> findBySkuId(String skuId);

    // 3. (Nâng cao) Query đếm tổng số lượng đã bán của 1 SKU
    // Hàm này rất hữu ích để làm tính năng "Đã bán: 1.2k" hiển thị ra ngoài
    @Query("SELECT SUM(o.quantity) FROM OrderItem o WHERE o.skuId = :skuId")
    Long countTotalSoldBySkuId(String skuId);
}
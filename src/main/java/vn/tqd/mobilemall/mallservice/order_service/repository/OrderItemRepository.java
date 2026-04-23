package vn.tqd.mobilemall.mallservice.order_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.order_service.entity.OrderItem;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ISoldQtyProjection;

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
    // Đếm tổng số lượng đã bán của 1 FlashSaleItem dựa trên đơn hàng thành công
    // (Bỏ qua các đơn đã Hủy hoặc Chờ thanh toán quá lâu nếu cần)
    @Query("SELECT COALESCE(SUM(oi.quantity), 0) FROM OrderItem oi " +
            "JOIN oi.order o " +
            "WHERE oi.flashSaleItemId = :itemId " +
            "AND o.status <> 'CANCELLED'") // Chỉ tính đơn chưa hủy
    int sumSoldQuantityByFlashSaleItemId(@Param("itemId") String itemId);
    // Lấy danh sách userId đã mua sản phẩm Flash Sale này (Trừ đơn hủy)
    @Query("SELECT DISTINCT o.userId FROM OrderItem oi " +
            "JOIN oi.order o " +
            "WHERE oi.flashSaleItemId = :flashSaleItemId " +
            "AND o.status <> 'CANCELLED'")
    List<String> findUserIdsByFlashSaleItem(@Param("flashSaleItemId") String flashSaleItemId);
    // Tính tổng số lượng đã bán của 1 SKU (Chỉ tính đơn thành công)
    // COALESCE(SUM(...), 0) để trả về 0 nếu chưa bán được cái nào thay vì null
    @Query("SELECT COALESCE(SUM(oi.quantity), 0) FROM OrderItem oi " +
            "JOIN oi.order o " +
                "WHERE oi.skuId = :skuId AND o.status <> 'CANCELLED'") // Hoặc trạng thái phù hợp
    int sumSoldQuantityBySkuId(@Param("skuId") String skuId);
    // Tính tổng số lượng item này trong các đơn hàng THÀNH CÔNG
    // COALESCE(..., 0) nghĩa là: Nếu Sum ra Null thì trả về 0

    // Hàm này để dùng cho việc Sync toàn bộ (Quét 1 lần lấy hết SKU)
    @Query("SELECT oi.skuId as skuId, SUM(oi.quantity) as totalSold " +
            "FROM OrderItem oi JOIN oi.order o " +
            "WHERE o.status NOT IN ('CANCELLED') " +
            "GROUP BY oi.skuId")
    List<ISoldQtyProjection> sumSoldQuantityForAllSkus();
}



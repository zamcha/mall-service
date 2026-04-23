package vn.tqd.mobilemall.mallservice.payment_service.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.payment_service.entity.PaymentTransaction;

import java.util.Optional;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, String> {

    // Tìm giao dịch theo mã đơn hàng (để check xem đơn này đã thanh toán chưa hoặc xem lịch sử)
    Optional<PaymentTransaction> findByOrderId(String orderId);

    // Nếu sau này cần tìm theo mã tham chiếu ngân hàng (để xử lý IPN từ VNPAY)
    Optional<PaymentTransaction> findByReferenceNumber(String referenceNumber);
    // HÀM MỚI: Tìm kiếm cho Admin
    // - keyword: Tìm trong OrderId, TransactionNo, hoặc ReferenceNumber
    // - status: Lọc theo trạng thái (SUCCESS, FAILED...)
    @Query("SELECT p FROM PaymentTransaction p WHERE " +
            "(:status IS NULL OR p.status = :status) AND " +
            "(:keyword IS NULL OR p.orderId LIKE %:keyword% OR p.transactionNo LIKE %:keyword% OR p.referenceNumber LIKE %:keyword%)")
    Page<PaymentTransaction> findAllByFilter(
            @Param("status") String status,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
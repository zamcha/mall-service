package vn.tqd.mobilemall.mallservice.payment_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.payment_service.entity.PaymentTransaction;

import java.util.Optional;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, String> {

    // Tìm giao dịch theo mã đơn hàng (để check xem đơn này đã thanh toán chưa hoặc xem lịch sử)
    Optional<PaymentTransaction> findByOrderId(String orderId);

    // Nếu sau này cần tìm theo mã tham chiếu ngân hàng (để xử lý IPN từ VNPAY)
    Optional<PaymentTransaction> findByReferenceNumber(String referenceNumber);
}
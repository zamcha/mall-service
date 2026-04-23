package vn.tqd.mobilemall.mallservice.payment_service.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.tqd.mobilemall.mallservice.payment_service.dto.request.PaymentProcessRequest;
import vn.tqd.mobilemall.mallservice.payment_service.dto.request.RefundRequest;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentProcessResponse;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentTransactionResponse;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.VnPayIpnResponse;

import java.util.Map;

public interface PaymentService {

    /**
     * 1. TẠO YÊU CẦU THANH TOÁN
     * Sinh ra URL để redirect khách sang VNPay/Momo
     */
    PaymentProcessResponse processPayment(PaymentProcessRequest request, HttpServletRequest httpServletRequest);

    /**
     * 2. XỬ LÝ KẾT QUẢ TRẢ VỀ (Return URL - Cho User xem)
     * Dùng để hiển thị giao diện: "Chúc mừng bạn đã thanh toán thành công"
     */
    PaymentTransactionResponse handleVnPayReturn(Map<String, String> queryParams);

    /**
     * 3. XỬ LÝ IPN (Instant Payment Notification - Cho Server update DB)
     * Server VNPay gọi ngầm vào API này. Đây là nơi chính xác nhất để update status đơn hàng.
     */
    VnPayIpnResponse handleVnPayIpn(Map<String, String> queryParams);

    /**
     * 4. CHECK TRẠNG THÁI GIAO DỊCH (Re-query)
     * Dùng cho Cron Job quét các đơn "Pending" quá lâu để cập nhật lại
     */
    void syncTransactionStatus(String orderId, HttpServletRequest request);

    /**
     * 5. HOÀN TIỀN (Refund)
     * Dùng khi Hủy đơn đã thanh toán, hoặc Lỗi hệ thống sau khi trừ tiền
     */
    void refundPayment(RefundRequest request, HttpServletRequest httpServletRequest);

    /**
     * 6. LẤY LỊCH SỬ GIAO DỊCH
     */
    PaymentTransactionResponse getTransactionByOrderId(String orderId);

    String getVnPayRedirectUrl(Map<String, String> queryParams);
    Page<PaymentTransactionResponse> getAllTransactions(String status, String keyword, Pageable pageable);

}
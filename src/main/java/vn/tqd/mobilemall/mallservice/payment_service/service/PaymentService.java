package vn.tqd.mobilemall.mallservice.payment_service.service;

import jakarta.servlet.http.HttpServletRequest;
import vn.tqd.mobilemall.mallservice.payment_service.dto.request.PaymentProcessRequest;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentProcessResponse;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentTransactionResponse;

import java.util.Map;

public interface PaymentService {

    /**
     * Xử lý thanh toán (COD, Banking, VNPAY...)
     * @param request Thông tin yêu cầu thanh toán
     * @return Kết quả xử lý (Message, URL redirect...)
     */
    PaymentProcessResponse processPayment(PaymentProcessRequest request, HttpServletRequest httpServletRequest);

    /**
     * Lấy thông tin giao dịch của một đơn hàng (Dùng cho API xem lịch sử)
     * @param orderId Mã đơn hàng
     * @return Thông tin chi tiết giao dịch
     */
    PaymentTransactionResponse getTransactionByOrderId(String orderId);
    PaymentTransactionResponse handleVnPayCallback( Map<String, String> queryParams);
}
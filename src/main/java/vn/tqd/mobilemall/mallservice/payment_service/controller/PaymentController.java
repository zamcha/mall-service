package vn.tqd.mobilemall.mallservice.payment_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.tqd.mobilemall.common.api.response.ApiResponse;

import vn.tqd.mobilemall.mallservice.payment_service.dto.request.PaymentProcessRequest;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentProcessResponse;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentTransactionResponse;
import vn.tqd.mobilemall.mallservice.payment_service.service.PaymentService;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payment")
@RequiredArgsConstructor
@Tag(name = "Payment Controller", description = "API Thanh toán")
public class PaymentController {

    private final PaymentService paymentService;

    @Operation(summary = "Xử lý thanh toán cho đơn hàng")
    @PostMapping("/process")
    public ResponseEntity<ApiResponse<PaymentProcessResponse>> processPayment(@RequestBody PaymentProcessRequest request,
                                                                              HttpServletRequest httpServletRequest) {
        PaymentProcessResponse response = paymentService.processPayment(request,httpServletRequest);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
    @Operation(summary = "Xem lịch sử giao dịch của đơn hàng")
    @GetMapping("/history/{orderId}")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> getTransactionHistory(@PathVariable String orderId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getTransactionByOrderId(orderId)));
    }

    // API nhận kết quả trả về từ VNPAY
    @GetMapping("/vnpay-return")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> vnpayReturn(@RequestParam(required = false) Map<String, String> queryParams) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.handleVnPayCallback(queryParams)));
    }
}
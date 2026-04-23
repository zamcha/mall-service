package vn.tqd.mobilemall.mallservice.payment_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse; // <--- Import mới
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.tqd.mobilemall.common.api.response.ApiResponse;

import vn.tqd.mobilemall.mallservice.payment_service.dto.request.PaymentProcessRequest;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentProcessResponse;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentTransactionResponse;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.VnPayIpnResponse;
import vn.tqd.mobilemall.mallservice.payment_service.service.PaymentService;

import java.io.IOException; // <--- Import mới
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payment")
@RequiredArgsConstructor
@Tag(name = "Payment Controller", description = "API Thanh toán & Tích hợp VNPay")
public class PaymentController {

    private final PaymentService paymentService;

    // 1. TẠO URL THANH TOÁN
    @Operation(summary = "Tạo URL thanh toán (Redirect user sang VNPay)")
    @PostMapping("/process")
    public ResponseEntity<ApiResponse<PaymentProcessResponse>> processPayment(
            @RequestBody PaymentProcessRequest request,
            HttpServletRequest httpServletRequest) {

        PaymentProcessResponse response = paymentService.processPayment(request, httpServletRequest);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // 2. KẾT QUẢ TRẢ VỀ (Return URL)
    // User thanh toán xong -> VNPay redirect về đây -> Backend xử lý và TỰ ĐỘNG Redirect về Frontend
    @Operation(summary = "Xử lý kết quả trả về từ VNPay (Return URL)")
    @GetMapping("/vnpay-return")
    public void vnpayReturn( // <--- Đổi thành void vì ta sẽ redirect
                             @RequestParam(required = false) Map<String, String> queryParams,
                             HttpServletResponse response // <--- Inject object này để điều hướng trình duyệt
    ) throws IOException {

        // Gọi Service để lấy URL đích (Success hoặc Failed page của Frontend)
        String redirectUrl = paymentService.getVnPayRedirectUrl(queryParams);

        // Thực hiện chuyển hướng trình duyệt của User về Frontend
        response.sendRedirect(redirectUrl);
    }

    // 3. IPN (Instant Payment Notification) - QUAN TRỌNG
    // Server VNPay gọi ngầm vào đây để báo kết quả.
    // Lưu ý: Return type là VnPayIpnResponse (Raw JSON), KHÔNG bọc trong ApiResponse wrapper
    @Operation(summary = "IPN Listener (Dành riêng cho Server VNPay gọi)")
    @GetMapping("/vnpay-ipn")
    public VnPayIpnResponse vnpayIpn(@RequestParam(required = false) Map<String, String> queryParams) {

        // Gọi hàm handleVnPayIpn (Hàm này update Database)
        return paymentService.handleVnPayIpn(queryParams);
    }
    // 4. QUẢN LÝ GIAO DỊCH (ADMIN ONLY)
    // API này hỗ trợ phân trang và tìm kiếm
    @Operation(summary = "Lấy danh sách lịch sử giao dịch (Chỉ Admin)")
    @GetMapping("/history") // Đổi path từ /history/{orderId} thành /history
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<PaymentTransactionResponse>>> getAllTransactions(
            @RequestParam(required = false) String status,   // Filter: SUCCESS, FAILED...
            @RequestParam(required = false) String keyword,  // Search: OrderId, Mã GD...
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        // Tạo đối tượng Pageable
        Sort sort = direction.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<PaymentTransactionResponse> result = paymentService.getAllTransactions(status, keyword, pageable);

        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
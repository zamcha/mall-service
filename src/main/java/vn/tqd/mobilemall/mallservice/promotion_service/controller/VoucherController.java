package vn.tqd.mobilemall.mallservice.promotion_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.tqd.mobilemall.common.api.response.ApiResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.ApplyVoucherRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.CreateVoucherRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.VoucherResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.service.VoucherService;
import vn.tqd.mobilemall.mallservice.utils.SecurityUtils;
import vn.tqd.mobilemall.mallservice.utils.UserCurrent;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/vouchers")
@RequiredArgsConstructor
@Tag(name = "Voucher Controller", description = "Quản lý Khuyến mãi")
public class VoucherController {

    private final VoucherService voucherService;
    // BỎ RedisService khỏi Controller, chuyển vào ServiceImpl

    // =========================================================================
    // ADMIN / MANAGER APIs
    // =========================================================================

    @Operation(summary = "Tạo voucher mới (Admin)")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PostMapping
    public ResponseEntity<ApiResponse<VoucherResponse>> createVoucher(@Valid @RequestBody CreateVoucherRequest request) {
        return ResponseEntity.ok(ApiResponse.success(voucherService.createVoucher(request)));
    }

    @Operation(summary = "Lấy danh sách tất cả voucher (Admin)")
    @GetMapping("/admin/all") // Nên đổi path khác với path public để tránh nhầm lẫn
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')") // <-- THÊM BẢO MẬT
    public ResponseEntity<ApiResponse<List<VoucherResponse>>> getAllVouchers() {
        return ResponseEntity.ok(ApiResponse.success(voucherService.getAllVouchers()));
    }

    @Operation(summary = "Xóa voucher theo id")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')") // <-- THÊM BẢO MẬT
    public ResponseEntity<ApiResponse<Void>> deleteVoucher(@PathVariable @NotBlank String id) { // Sửa tên hàm: getAllVouchers -> deleteVoucher
        voucherService.deleteVoucherById(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
    // 1. NÚT KHẨN CẤP: Nạp lại toàn bộ Cache từ DB lên Redis
    // Dùng khi: Redis bị mất dữ liệu, hoặc Admin vừa sửa DB thủ công
//    @PostMapping("/reload-cache")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<ApiResponse<String>> reloadCache() {
//        // Gọi hàm restoreMissingCache hoặc viết hàm reloadVoucherCache (force update)
//        voucherService.restoreMissingCache();
//        // Hoặc tốt hơn là viết hàm reloadVoucherCache riêng để force ghi đè (không cần check hasKey)
//
//        return ResponseEntity.ok(ApiResponse.success("Đã nạp lại dữ liệu vào Redis thành công."));
//    }

    // 2. NÚT BÁO CÁO: Kéo dữ liệu từ Redis về DB ngay lập tức
    // Dùng khi: Admin muốn xem số lượng đã dùng chính xác nhất ngay lúc này
//    @PostMapping("/sync-usage")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<ApiResponse<String>> syncUsage() {
//        // Gọi hàm mà Job đang dùng
//        voucherService.syncVoucherUsageFromRedisToDb();
//
//        return ResponseEntity.ok(ApiResponse.success("Đã đồng bộ số lượng sử dụng về Database."));
//    }
//    @PostMapping("/reload-voucher")
//    public ResponseEntity<?> reloadVoucher() {
//        voucherService.adminReloadVoucherCache();
//        return ResponseEntity.ok("Đã nạp lại Cache Voucher thành công!");
//    }
    // =========================================================================
    // PUBLIC / USER APIs
    // =========================================================================

    @Operation(summary = "Lấy danh sách voucher đang active (Cho khách hàng)")
    @GetMapping("/active") // Đổi my-vouchers thành active vì đây là voucher chung của hệ thống
    public ResponseEntity<ApiResponse<List<VoucherResponse>>> getActiveVouchers() {
        return ResponseEntity.ok(ApiResponse.success(voucherService.getAllActiveVouchers()));
    }

    @Operation(summary = "Kiểm tra và tính tiền giảm giá (User check giá)")
    @PostMapping("/calculate")
    public ResponseEntity<ApiResponse<BigDecimal>> calculateDiscount(@Valid @RequestBody ApplyVoucherRequest request) {
        // API này Public để khách chưa login cũng check được mã giảm giá
        BigDecimal discount = voucherService.calculateDiscount(request.getCode(), request.getOrderTotal());
        return ResponseEntity.ok(ApiResponse.success(discount));
    }

    @Operation(summary = "Sử dụng Voucher (Khi đặt hàng)")
    @PostMapping("/use")
    @PreAuthorize("isAuthenticated()") // <-- Bắt buộc đăng nhập mới lấy được UserCurrent
    public ResponseEntity<ApiResponse<Void>> useVoucher(
            @RequestParam @NotBlank String code,
            @RequestParam @NotBlank String orderId,
            @RequestParam @NotBlank BigDecimal orderTotal) {

        UserCurrent userCurrent = SecurityUtils.getCurrentUser();
        voucherService.useVoucher(code, userCurrent.getUserID(), orderId, orderTotal);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "tìm kiếm voucher theo code")
    @GetMapping("/search")
    @PreAuthorize("permitAll()")
    public ResponseEntity<ApiResponse<VoucherResponse>> searchVoucher(@RequestParam @NotBlank String code) {
        return ResponseEntity.ok(ApiResponse.success(voucherService.getVoucherByCode(code)));
        }
    @Operation(summary = "Lấy số lượng còn lại của Voucher (Real-time Redis)")
    @GetMapping("/{code}/remaining")
    @PreAuthorize("permitAll()")
    public ResponseEntity<ApiResponse<Integer>> getVoucherRemaining(@PathVariable String code) {
        // Controller gọn gàng, logic Redis đẩy xuống Service
        return ResponseEntity.ok(ApiResponse.success(voucherService.getRemainingQuantity(code)));
    }
}
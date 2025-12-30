package vn.tqd.mobilemall.mallservice.promotion_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.NonNull;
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

    @Operation(summary = "Tạo voucher mới (Admin)")
    @PreAuthorize("hasAnyRole( 'ADMIN', 'MANAGER')")
    @PostMapping
    public ResponseEntity<ApiResponse<VoucherResponse>> createVoucher(@Valid @RequestBody CreateVoucherRequest request) {
        return ResponseEntity.ok(ApiResponse.success(voucherService.createVoucher(request)));
    }

    @Operation(summary = "Lấy danh sách voucher đang active (Cho khách hàng)")
    @GetMapping(value = "/my-vouchers")
    public ResponseEntity<ApiResponse<List<VoucherResponse>>> getActiveVouchers() {
        return ResponseEntity.ok(ApiResponse.success(voucherService.getAllActiveVouchers()));
    }
    @Operation(summary = "Lấy danh sách voucher cho Admin")
    @GetMapping()
    public ResponseEntity<ApiResponse<List<VoucherResponse>>> getAllVouchers() {
        return ResponseEntity.ok(ApiResponse.success(voucherService.getAllVouchers()));
    }
    @Operation(summary = "Xóa voucher theo id")
    @DeleteMapping("/{id}" )
    public ResponseEntity<ApiResponse<Void>> getAllVouchers(@PathVariable @NotBlank String id) {
        voucherService.deleteVoucherById(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }


    @Operation(summary = "Kiểm tra và tính tiền giảm giá (Áp dụng mã)")

    @PostMapping("/calculate")
    public ResponseEntity<ApiResponse<BigDecimal>> calculateDiscount(@Valid @RequestBody ApplyVoucherRequest request) {
        BigDecimal discount = voucherService.calculateDiscount(request.getCode(), request.getOrderTotal());
        return ResponseEntity.ok(ApiResponse.success(discount));
    }
    @PostMapping("/use")
    public ResponseEntity<Void> useVoucher(@RequestParam @NotBlank String code, @RequestParam @NotBlank String orderId,@RequestParam @NotBlank BigDecimal orderTotal) {
        UserCurrent userCurrent = SecurityUtils.getCurrentUser();
        voucherService.useVoucher(code, userCurrent.getUserID(), orderId,orderTotal);
        return ResponseEntity.ok().build();
    }

}
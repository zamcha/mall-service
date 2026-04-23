package vn.tqd.mobilemall.mallservice.promotion_service.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductService;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;
import vn.tqd.mobilemall.mallservice.promotion_service.service.VoucherService;

@RestController
@RequestMapping("/api/v1/admin/cache")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')") // Nhớ chặn quyền Admin
public class AdminCacheController {

    private final FlashSaleService flashSaleService;
    private final VoucherService voucherService;
    private final ProductService productService; // Dùng cho sync BestSeller

    @PostMapping("/reload-flash-sale")
    public ResponseEntity<vn.tqd.mobilemall.common.api.response.ApiResponse<String>> reloadFlashSale() {
        flashSaleService.syncStockFromRedisToDb();
        flashSaleService.adminReloadFlashSaleCache();
        return ResponseEntity.ok(vn.tqd.mobilemall.common.api.response.ApiResponse.success("Đã nạp lại Cache Flash Sale thành công!"));
    }

    @PostMapping("/reload-voucher")
    public ResponseEntity<vn.tqd.mobilemall.common.api.response.ApiResponse<String>> reloadVoucher() {
        voucherService.syncVoucherUsageFromRedisToDb();
        voucherService.adminReloadVoucherCache();
        return ResponseEntity.ok(vn.tqd.mobilemall.common.api.response.ApiResponse.success("Đã nạp lại Cache Voucher thành công!"));
    }

    @PostMapping("/reload-best-seller")
    public ResponseEntity<vn.tqd.mobilemall.common.api.response.ApiResponse<String>> reloadBestSeller() {
        productService.syncAllSoldQuantitiesToRedis();
        return ResponseEntity.ok(vn.tqd.mobilemall.common.api.response.ApiResponse.success("Đã nạp lại Cache Best Seller thành công!"));
    }
}
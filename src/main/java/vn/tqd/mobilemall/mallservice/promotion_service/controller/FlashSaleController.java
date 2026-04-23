package vn.tqd.mobilemall.mallservice.promotion_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import vn.tqd.mobilemall.common.api.response.ApiResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.AddProductToFlashSaleRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.CreateFlashSaleRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.FlashSaleResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/flash-sales")
@RequiredArgsConstructor
@Tag(name = "Flash Sale Controller", description = "Quản lý chương trình Flash Sale")
public class FlashSaleController {

    private final FlashSaleService flashSaleService;
    // Không inject RedisService vào Controller, hãy để Service xử lý

    // =========================================================================
    // ADMIN / MANAGER APIs
    // =========================================================================

    @Operation(summary = "Tạo chương trình Flash Sale mới")
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<FlashSaleResponse>> createFlashSale(
            @RequestBody CreateFlashSaleRequest request) {
        return ResponseEntity.ok(ApiResponse.success(flashSaleService.createFlashSale(request)));
    }

    @Operation(summary = "Thêm sản phẩm vào phiên Flash Sale")
    @PostMapping("/{id}/items")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<Void>> addItemsToFlashSale(
            @PathVariable("id") String flashSaleId,
            @RequestBody List<AddProductToFlashSaleRequest> items) {
        flashSaleService.addItemsToFlashSale(flashSaleId, items);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Bật/Tắt trạng thái phiên thủ công")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<Void>> toggleStatus(
            @PathVariable("id") String flashSaleId,
            @RequestParam Boolean isActive) {
        flashSaleService.toggleStatus(flashSaleId, isActive);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Xem chi tiết 1 phiên (Góc nhìn Admin)")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<FlashSaleResponse>> getFlashSaleById(
            @PathVariable("id") String flashSaleId) {
        return ResponseEntity.ok(ApiResponse.success(flashSaleService.getFlashSaleById(flashSaleId)));
    }

    @Operation(summary = "Lấy danh sách các phiên (Quản trị)")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<Page<FlashSaleResponse>>> getAllFlashSales(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success(flashSaleService.getAllFlashSales(pageable)));
    }
//    @Operation(summary = "Đồng bộ thủ công tồn kho Flash Sale từ Redis ve DB")
//    @PostMapping("/sync-cache")
//    @PreAuthorize("hasRole('ADMIN')") // Uncomment nếu có security
//    public ResponseEntity<ApiResponse<String>> syncCache() {
//        flashSaleService.syncStockFromRedisToDb();
//        return ResponseEntity.ok(ApiResponse.success("Đã đồng bộ tồn kho Flash Sale về Database thành công."));
//    }
//    @PostMapping("/reload-cache")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<ApiResponse<String>> reloadCache() {
//        flashSaleService.restoreMissingCache();
//
//        return ResponseEntity.ok(ApiResponse.success("Đã nạp lại dữ liệu vào Redis thành công."));
//    }
//    @PostMapping("/{flashSaleItemId}/recalculate-stock")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<ApiResponse<String>> recalculateStock(@PathVariable String flashSaleItemId) {
//        flashSaleService.recalculateStock(flashSaleItemId);
//        return ResponseEntity.ok(ApiResponse.success("Đã nạp lại dữ liệu vào Redis thành công."));
//    }
//    @PostMapping("/reload-flash-sale")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<?> reloadFlashSale() {
//        flashSaleService.adminReloadFlashSaleCache();
//        return ResponseEntity.ok("Đã nạp lại Cache Flash Sale thành công!");
//    }
    // =========================================================================
    // PUBLIC APIs (Frontend User & Guest)
    // =========================================================================

    /**
     * API này Frontend gọi liên tục (polling) để hiển thị thanh loading tồn kho
     * Cần tốc độ cực nhanh -> Public access (Không cần login cũng xem được)
     */
    @Operation(summary = "Lấy tồn kho Real-time (Redis)")
    @GetMapping("/items/{itemId}/stock")
    // Không để @PreAuthorize chặn ở đây, hoặc dùng @PreAuthorize("permitAll()")
    @PreAuthorize("permitAll()")
    public ResponseEntity<ApiResponse<Integer>> getRealTimeStock(@PathVariable String itemId) {
        // Controller chỉ gọi Service, không chứa logic Redis/DB
        Integer stock = flashSaleService.getRealTimeStock(itemId);
        return ResponseEntity.ok(ApiResponse.success(stock));
    }

    // Nên bổ sung thêm API cho User xem các phiên đang diễn ra
    @Operation(summary = "Lấy danh sách Flash Sale đang diễn ra (Cho User)")
    @GetMapping("/active")
    @PreAuthorize("permitAll()")
    public ResponseEntity<ApiResponse<List<FlashSaleResponse>>> getActiveFlashSales() {
        return ResponseEntity.ok(ApiResponse.success(flashSaleService.getUpcomingFlashSales()));
    }
}
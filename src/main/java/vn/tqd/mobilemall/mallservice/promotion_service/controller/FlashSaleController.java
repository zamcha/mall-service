package vn.tqd.mobilemall.mallservice.promotion_service.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import vn.tqd.mobilemall.common.api.response.ApiResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.AddProductToFlashSaleRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.CreateFlashSaleRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.FlashSaleResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/flash-sales") // Đường dẫn dành cho Admin
@RequiredArgsConstructor
public class FlashSaleController {

    private final FlashSaleService flashSaleService;

    /**
     * 1. Tạo chương trình Flash Sale mới
     * POST /api/v1/admin/flash-sales
     */
    @PostMapping
    public ResponseEntity<ApiResponse<FlashSaleResponse>> createFlashSale(
            @RequestBody CreateFlashSaleRequest request) {

        FlashSaleResponse response = flashSaleService.createFlashSale(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 2. Thêm sản phẩm vào phiên Flash Sale
     * POST /api/v1/admin/flash-sales/{id}/items
     */
    @PostMapping("/{id}/items")
    public ResponseEntity<ApiResponse<Void>> addItemsToFlashSale(
            @PathVariable("id") String flashSaleId,
            @RequestBody List<AddProductToFlashSaleRequest> items) {

        flashSaleService.addItemsToFlashSale(flashSaleId, items);

        // Trả về success nhưng data là null, kèm message
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * 3. Bật/Tắt trạng thái phiên thủ công
     * PUT /api/v1/admin/flash-sales/{id}/status?isActive=true
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Void>> toggleStatus(
            @PathVariable("id") String flashSaleId,
            @RequestParam Boolean isActive) {

        flashSaleService.toggleStatus(flashSaleId, isActive);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * 4. Xem chi tiết 1 phiên
     * GET /api/v1/admin/flash-sales/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FlashSaleResponse>> getFlashSaleById(
            @PathVariable("id") String flashSaleId) {

        FlashSaleResponse response = flashSaleService.getFlashSaleById(flashSaleId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 5. Lấy danh sách các phiên (Phân trang)
     * GET /api/v1/admin/flash-sales?page=1&size=10
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<FlashSaleResponse>>> getAllFlashSales(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {

        // PageRequest của Spring tính từ 0, nên nếu client gửi 1 thì phải trừ đi 1
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("createdAt").descending());

        Page<FlashSaleResponse> responsePage = flashSaleService.getAllFlashSales(pageable);
        return ResponseEntity.ok(ApiResponse.success(responsePage));
    }
}
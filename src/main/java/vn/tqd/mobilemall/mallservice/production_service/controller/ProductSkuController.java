package vn.tqd.mobilemall.mallservice.production_service.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.tqd.mobilemall.common.api.response.ApiResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.SkuPriceRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.SkuStockRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSkuResponse;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductSkuService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/skus")
@RequiredArgsConstructor
public class ProductSkuController {

    private final ProductSkuService skuService;

    // =========================================================================
    // 1. READ OPERATIONS (Public / Internal Service)
    // =========================================================================

    /**
     * Lấy chi tiết 1 SKU theo ID
     * URL: GET /api/v1/skus/{id}
     * Dùng khi: User chọn phân loại màu/dung lượng để xem giá
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductSkuResponse>> getSkuById(@PathVariable String id) {
        ProductSkuResponse response = skuService.getSkuById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Lấy danh sách SKU theo danh sách ID (Batch Request)
     * URL: GET /api/v1/skus/by-ids?ids=id1,id2,id3
     * Dùng khi: Frontend load lại Giỏ hàng (check giá và tồn kho mới nhất cho toàn bộ item)
     */
    @GetMapping("/by-ids")
    public ResponseEntity<ApiResponse<List<ProductSkuResponse>>> getSkusByIds(@RequestParam List<String> ids) {
        List<ProductSkuResponse> response = skuService.getSkusByIds(ids);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // =========================================================================
    // 2. UPDATE OPERATIONS (Admin / Warehouse Manager)
    // =========================================================================

    /**
     * Cập nhật giá bán nhanh (Admin)
     * URL: PATCH /api/v1/skus/{id}/price
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PatchMapping("/{id}/price")
    public ResponseEntity<ApiResponse<Void>> updatePrice(
            @PathVariable String id,
            @Valid @RequestBody SkuPriceRequest request) {

        skuService.updatePrice(id, request.getPrice(), request.getOriginalPrice());
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * Cập nhật tồn kho nhanh (Thủ kho nhập hàng)
     * URL: PATCH /api/v1/skus/{id}/stock
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PatchMapping("/{id}/stock")
    public ResponseEntity<ApiResponse<Void>> updateStock(
            @PathVariable String id,
            @Valid @RequestBody SkuStockRequest request) {

        skuService.updateStock(id, request.getStockQuantity());
        return ResponseEntity.ok(ApiResponse.success(null));
    }

}
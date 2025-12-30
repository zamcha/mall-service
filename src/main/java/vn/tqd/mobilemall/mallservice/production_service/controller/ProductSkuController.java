package vn.tqd.mobilemall.mallservice.production_service.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.tqd.mobilemall.common.api.response.ApiResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.SkuPriceRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.SkuStockRequest;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductSkuService;

@RestController
@RequestMapping("/api/v1/skus")
@RequiredArgsConstructor
public class ProductSkuController {

    private final ProductSkuService skuService;

    /**
     * Cập nhật giá nhanh (Dùng cho Admin đổi giá Flash Sale)
     * PATCH /api/v1/skus/{id}/price
     */
    @PreAuthorize("hasAnyRole( 'ADMIN', 'MANAGER')")
    @PatchMapping("/{id}/price")
    public ResponseEntity<ApiResponse<Void>> updatePrice(
            @PathVariable String id,
            @Valid @RequestBody SkuPriceRequest request) {

        skuService.updatePrice(id, request.getPrice(), request.getOriginalPrice());
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * Cập nhật tồn kho nhanh (Dùng cho thủ kho nhập hàng)
     * PATCH /api/v1/skus/{id}/stock
     */
    @PreAuthorize("hasAnyRole( 'ADMIN', 'MANAGER')")
    @PatchMapping("/{id}/stock")
    public ResponseEntity<ApiResponse<Void>> updateStock(
            @PathVariable String id,
            @Valid @RequestBody SkuStockRequest request) {

        skuService.updateStock(id, request.getStockQuantity());
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
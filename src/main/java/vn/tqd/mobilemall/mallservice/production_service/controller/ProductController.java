package vn.tqd.mobilemall.mallservice.production_service.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.tqd.mobilemall.common.api.response.ApiResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductCreateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductUpdateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductDetailResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSkuResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSummaryResponse;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    // =========================================================================
    // 1. WRITE OPERATIONS (Admin/Manager Only)
    // =========================================================================

    /**
     * TẠO MỚI SẢN PHẨM
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PostMapping
    public ResponseEntity<ApiResponse<String>> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        String productId = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(productId));
    }

    /**
     * CẬP NHẬT SẢN PHẨM
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> updateProduct(
            @PathVariable String id,
            @Valid @RequestBody ProductUpdateRequest request) {
        productService.updateProduct(id, request);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * XÓA SẢN PHẨM (Soft Delete)
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable String id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * XÓA PHIÊN BẢN (SKU) LẺ
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @DeleteMapping("/skus/{skuId}") // Sửa lại đường dẫn cho chuẩn RESTful
    public ResponseEntity<ApiResponse<Void>> deleteProductSku(@PathVariable String skuId) {
        productService.deleteProductSku(skuId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // =========================================================================
    // 2. READ OPERATIONS (Public)
    // =========================================================================

    /**
     * LẤY CHI TIẾT THEO SLUG (Cho trang chi tiết sản phẩm - Storefront)
     * URL: GET /api/v1/products/iphone-15-pro-max
     */
    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> getProductBySlug(@PathVariable String slug) {
        ProductDetailResponse response = productService.getProductBySlug(slug);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * [MỚI] LẤY CHI TIẾT THEO ID (Cho Admin sửa hoặc Cart Service gọi check)
     * URL: GET /api/v1/products/id/uuid-cua-san-pham
     */
    @GetMapping("/id/{id}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> getProductById(@PathVariable String id) {
        ProductDetailResponse response = productService.getProductById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * TÌM KIẾM & DANH SÁCH TỔNG HỢP (Gộp search và getAll vào đây)
     * URL: GET /api/v1/products?keyword=abc&categoryId=xyz
     * Nếu không truyền param -> Trả về tất cả (có phân trang)
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<ProductSummaryResponse>>> getProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) String brandId,
            @ParameterObject
            @PageableDefault(size = 20, page = 0, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        // Gọi hàm searchProducts (hàm này đã cover cả logic lấy tất cả nếu keyword null)
        Page<ProductSummaryResponse> result = productService.searchProducts(keyword, categoryId, brandId, pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * [MỚI] LẤY DANH SÁCH THEO LIST ID (Dùng cho Giỏ hàng / Internal Service)
     * URL: GET /api/v1/products/by-ids?ids=id1,id2,id3
     */
    @GetMapping("/by-ids")
    public ResponseEntity<ApiResponse<List<ProductSummaryResponse>>> getProductsByIds(@RequestParam List<String> ids) {
        List<ProductSummaryResponse> result = productService.getProductsByIds(ids);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
    @GetMapping("/best-sellers")
    public ResponseEntity<ApiResponse<List<ProductSkuResponse>>> getBestSellers(
            @RequestParam(defaultValue = "10") int limit) {

        return ResponseEntity.ok(ApiResponse.success(productService.getBestSellers(limit)));
    }
}
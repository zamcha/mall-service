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
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSummaryResponse;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductService;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /**
     * 1. TẠO MỚI SẢN PHẨM (Admin)
     * POST /api/v1/products
     * Body: ProductCreateRequest (JSON)
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PostMapping
    public ResponseEntity<ApiResponse<String>> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        String productId = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(productId));
    }

    /**
     * 2. CẬP NHẬT SẢN PHẨM (Admin)
     * PUT /api/v1/products/{id}
     * Body: ProductUpdateRequest (JSON)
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
     * 3. XÓA SẢN PHẨM (Soft Delete - Admin)
     * DELETE /api/v1/products/{id}
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable String id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
    @PreAuthorize("hasAnyRole( 'ADMIN', 'MANAGER')")
    @DeleteMapping("/productSku/{skuId}")
    public ResponseEntity<ApiResponse<Void>> deleteProductSku(@PathVariable String skuId) {
        productService.deleteProductSku(skuId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * 4. LẤY CHI TIẾT SẢN PHẨM (Public/Storefront)
     * GET /api/v1/products/{slug}
     * Dùng Slug để URL thân thiện SEO (VD: /iphone-15-pro-max)
     */
    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> getProductBySlug(@PathVariable String slug) {
        ProductDetailResponse response = productService.getProductBySlug(slug);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 5. TÌM KIẾM & LỌC SẢN PHẨM (Public/Storefront/Admin Listing)
     * GET /api/v1/products
     * Params:
     * - keyword: Tìm theo tên
     * - categoryId: Lọc theo danh mục
     * - brandId: Lọc theo thương hiệu
     * - page: Trang số mấy (mặc định 0)
     * - size: Số lượng item/trang (mặc định 20)
     * - sort: Sắp xếp (VD: sort=createdAt,desc)
     */
    @GetMapping(value = "/search")
    public ResponseEntity<ApiResponse<Page<ProductSummaryResponse>>> searchProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) String brandId,
            @ParameterObject
            @PageableDefault(size = 20, page = 0, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Page<ProductSummaryResponse> result = productService.searchProducts(keyword, categoryId, brandId, pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
      @GetMapping
    public ResponseEntity<ApiResponse<Page<ProductDetailResponse>>> getAllProducts(
            @ParameterObject
            @PageableDefault(size = 10, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        Page<ProductDetailResponse> result = productService.getAllProducts(pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
    @GetMapping(value="/summary")
    public ResponseEntity<ApiResponse<Page<ProductSummaryResponse>>> getSummaryProduct(
            @ParameterObject
            @PageableDefault(size = 10, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        Page<ProductSummaryResponse> result = productService.getSummaryProduct(pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
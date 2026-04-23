package vn.tqd.mobilemall.mallservice.production_service.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.tqd.mobilemall.common.api.response.ApiResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.BrandRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.BrandResponse;
import vn.tqd.mobilemall.mallservice.production_service.service.BrandService;


@RestController
@RequestMapping("/api/v1/brands")
@RequiredArgsConstructor
public class BrandController {

    private final BrandService brandService;

    // 1. Tạo mới
    @PreAuthorize("hasAnyRole( 'ADMIN', 'MANAGER')")
    @PostMapping
    public ResponseEntity<ApiResponse<String>> createBrand(@Valid @RequestBody BrandRequest request) {
        return ResponseEntity.ok(ApiResponse.success(brandService.createBrand(request)));
    }

    // 2. Cập nhật
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PutMapping ("/{id}")
    public ResponseEntity<ApiResponse<Void>> updateBrand(
            @PathVariable String id,
            @Valid @RequestBody BrandRequest request) {
        brandService.updateBrand(id, request);
        return ResponseEntity.ok(ApiResponse.success( null));
    }

    // 3. Xóa
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteBrand(@PathVariable String id) {
        brandService.deleteBrand(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // 4. Lấy chi tiết
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BrandResponse>> getBrand(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(brandService.getBrandById(id)));
    }

    // 5. Lấy danh sách
    @GetMapping
    public ResponseEntity<ApiResponse<Page<BrandResponse>>> getAllBrands(
            // Thêm @ParameterObject vào trước @PageableDefault
            @ParameterObject
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC)
            Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.success(brandService.getAllBrands(pageable)));
    }
}
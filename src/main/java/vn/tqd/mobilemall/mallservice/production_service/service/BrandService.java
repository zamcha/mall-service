package vn.tqd.mobilemall.mallservice.production_service.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.BrandRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.BrandResponse;

import java.util.List;

public interface BrandService {
    String createBrand(BrandRequest request);
    Page<BrandResponse> getAllBrands(Pageable pageable);
    void updateBrand(String brandId, BrandRequest request);
    void deleteBrand(String brandId);
    BrandResponse getBrandById(String brandId);
}

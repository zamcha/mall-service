package vn.tqd.mobilemall.mallservice.production_service.service.impls;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.BrandRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.BrandResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.Brand;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.production_service.mapper.BrandMapper;
import vn.tqd.mobilemall.mallservice.production_service.repository.BrandRepository;
import vn.tqd.mobilemall.mallservice.production_service.repository.ProductRepository;
import vn.tqd.mobilemall.mallservice.production_service.service.BrandService;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BrandServiceImpl implements BrandService {

    private final BrandRepository brandRepository;
    private final ProductRepository productRepository; // Cần inject để check ràng buộc khi xóa
    private final BrandMapper brandMapper;

    @Override
    @Transactional
    public String createBrand(BrandRequest request) {
        Brand brand = brandMapper.toEntity(request);
        brand.setId(UUID.randomUUID().toString());
        brandRepository.save(brand);
        return brand.getId();
    }

    @Override
    @Transactional
    public void updateBrand(String brandId, BrandRequest request) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new ResourceNotFoundException("Thương hiệu không tồn tại với ID: " + brandId));

        // MapStruct tự động cập nhật các trường thay đổi (name, logo, description)
        brandMapper.updateEntityFromRequest(request, brand);

        brandRepository.save(brand);
    }

    @Override
    @Transactional
    public void deleteBrand(String brandId) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new ResourceNotFoundException("Thương hiệu không tồn tại"));

        // QUAN TRỌNG: Kiểm tra xem có sản phẩm nào đang dùng Brand này không?
        // Ta dùng method count thay vì find list để tối ưu hiệu năng
        // Bạn cần thêm method: boolean existsByBrandId(String brandId) vào ProductRepository
        if (productRepository.existsByBrandId(brandId)) {
            throw new RuntimeException("Không thể xóa thương hiệu này vì vẫn còn sản phẩm liên kết. Vui lòng xóa sản phẩm trước.");
        }

        brandRepository.delete(brand);
    }

    @Override
    @Transactional(readOnly = true)
    public BrandResponse getBrandById(String brandId) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new ResourceNotFoundException("Thương hiệu không tồn tại"));
        return brandMapper.toResponse(brand);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BrandResponse> getAllBrands(Pageable pageable) {
        Page<Brand> brandPage = brandRepository.findAll(pageable);
        return brandPage.map(brandMapper::toResponse);
    }
}
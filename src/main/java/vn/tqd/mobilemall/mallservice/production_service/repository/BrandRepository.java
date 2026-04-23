package vn.tqd.mobilemall.mallservice.production_service.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.BrandResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.Brand;

import java.util.List;

@Repository
public interface BrandRepository extends JpaRepository<Brand, String> {

    // Tìm kiếm theo tên (có phân trang)
    Page<Brand> findByNameContainingIgnoreCase(String name, Pageable pageable);

    // Lấy tất cả brand active (thường dùng cho Dropdown list lọc sản phẩm)
    // Không cần phân trang vì số lượng hãng thường ít (< 100)
    List<Brand> findAllByOrderByNameAsc();


}
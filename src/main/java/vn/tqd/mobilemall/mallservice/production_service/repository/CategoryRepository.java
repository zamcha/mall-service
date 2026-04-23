package vn.tqd.mobilemall.mallservice.production_service.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.CategoryResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.Category;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, String> {

    Optional<Category> findBySlug(String slug);

    // Lấy các danh mục gốc (Level 1) để hiển thị Menu
    // Thường menu không cần phân trang, nhưng nếu bạn làm Admin Dashboard thì có thể thêm Pageable
    List<Category> findByParentIsNullAndIsActiveTrue();

    // Tìm category con theo cha
    List<Category> findByParentId(String parentId);

    // Kiểm tra slug tồn tại chưa (khi tạo mới)
    boolean existsBySlug(String slug);
    boolean existsByParentId(String parentId);

}
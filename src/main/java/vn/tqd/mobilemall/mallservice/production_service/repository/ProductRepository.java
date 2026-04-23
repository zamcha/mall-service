package vn.tqd.mobilemall.mallservice.production_service.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.production_service.entity.Product;

import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {

    // ==========================================
    // 1. NHÓM QUERY CHO TRANG DANH SÁCH (LISTING)
    // ==========================================

    // Tìm kiếm cơ bản: Theo Category + Active + Chưa xóa (Có phân trang)
    Page<Product> findByCategoryIdAndIsActiveTrueAndIsDeletedFalse(String categoryId, Pageable pageable);

    // Tìm kiếm theo Brand
    Page<Product> findByBrandIdAndIsActiveTrueAndIsDeletedFalse(String brandId, Pageable pageable);

    // Tìm kiếm theo tên (Search bar)
    Page<Product> findByNameContainingIgnoreCaseAndIsActiveTrueAndIsDeletedFalse(String name, Pageable pageable);

    // Query tổng hợp (Thường dùng Specification sẽ tốt hơn, nhưng dùng @Query cũng ổn)
    // Tìm sản phẩm active, chưa xóa, khớp từ khóa
    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.isDeleted = false " +
            "AND (:keyword IS NULL OR lower(p.name) LIKE lower(concat('%', :keyword, '%'))) " +
            "AND (:categoryId IS NULL OR p.category.id = :categoryId) " +
            "AND (:brandId IS NULL OR p.brand.id = :brandId)")
    Page<Product> searchProducts(@Param("keyword") String keyword,
                                 @Param("categoryId") String categoryId,
                                 @Param("brandId") String brandId,
                                 Pageable pageable);

    // ==========================================
    // 2. NHÓM QUERY CHO TRANG CHI TIẾT (DETAIL)
    // ==========================================

    // KỸ THUẬT TỐI ƯU: JOIN FETCH
    // Lấy sản phẩm kèm luôn Category, Brand, SKUs, Images chỉ trong 1 Query
    // Lưu ý: Không dùng cái này với Pageable (sẽ bị cảnh báo in-memory paging)
    @Query("SELECT DISTINCT p FROM Product p " +
            "LEFT JOIN FETCH p.category " +
            "LEFT JOIN FETCH p.brand " +
            "LEFT JOIN FETCH p.skus " +
            "WHERE p.slug = :slug AND p.isActive = true AND p.isDeleted = false")
    Optional<Product> findBySlugWithSkus(@Param("slug") String slug);

    // Query 2: Lấy Product + Images (Chỉ fetch Images)
    @Query("SELECT DISTINCT p FROM Product p " +
            "LEFT JOIN FETCH p.images " +
            "WHERE p.slug = :slug")
    Product findBySlugWithImages(@Param("slug") String slug);

    boolean existsBySlug(String slug);

    // --- BỔ SUNG CÁC METHOD NÀY ĐỂ CHECK RÀNG BUỘC KHI XÓA ---

    // Dùng cho CategoryServiceImpl.deleteCategory
    boolean existsByCategoryId(String categoryId);

    // Dùng cho BrandServiceImpl.deleteBrand
    boolean existsByBrandId(String brandId);
//    @Query(value = "SELECT p.* FROM products p " +
//            "JOIN product_skus ps ON p.product_id = ps.product_id " +
//            "WHERE ps.sku_id = :skuId", nativeQuery = true)
//    Optional<Product> findProductBySkuId(@Param("skuId") String skuId);

}

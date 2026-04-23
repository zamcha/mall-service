package vn.tqd.mobilemall.mallservice.production_service.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductCreateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductUpdateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductDetailResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSkuResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSummaryResponse;

import java.util.List;

public interface ProductService {

    // --- WRITE OPERATIONS (Admin) ---

    String createProduct(ProductCreateRequest request);

    void updateProduct(String productId, ProductUpdateRequest request);

    void deleteProduct(String productId);

    // Xóa SKU lẻ (Lưu ý: Khi xóa SKU phải xóa Cache của Product cha chứa nó)
    void deleteProductSku(String skuId);


    // --- READ OPERATIONS (User & Admin) ---

    /**
     * Lấy chi tiết theo Slug (Dùng cho User xem Frontend - Cần Cache Redis)
     */
    ProductDetailResponse getProductBySlug(String slug);

    /**
     * Lấy chi tiết theo ID (Dùng cho Admin sửa, hoặc Service khác gọi - Cần Cache Redis)
     * => BỔ SUNG CÁI NÀY
     */
    ProductDetailResponse getProductById(String id);

    /**
     * Tìm kiếm tổng hợp (Dùng chung cho cả Listing, Search, Filter)
     * Trả về Summary để nhẹ gánh
     */
    Page<ProductSummaryResponse> searchProducts(String keyword, String categoryId, String brandId, Pageable pageable);

    // Bỏ hàm getAllProducts và getSummaryProduct vì searchProducts đã làm được việc đó rồi.

    // Nếu cần lấy danh sách ID để check tồn kho nội bộ (Batch request)
    List<ProductSummaryResponse> getProductsByIds(List<String> ids);
    List<ProductSkuResponse> getBestSellers(int limit);
//    ProductSummaryResponse getProductSummaryById(String id);
ProductDetailResponse getProductBaseInfo(String slug);
    void restoreSoldQuantitiesIfMissing();
    void syncAllSoldQuantitiesToRedis();
}
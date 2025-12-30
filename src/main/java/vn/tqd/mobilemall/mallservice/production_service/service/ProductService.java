package vn.tqd.mobilemall.mallservice.production_service.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductCreateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductUpdateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductDetailResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSummaryResponse;

public interface ProductService {

    /**
     * Tạo mới sản phẩm kèm SKU và Ảnh
     */
    String createProduct(ProductCreateRequest request);

    /**
     * Cập nhật thông tin sản phẩm và các phiên bản
     */
    void updateProduct(String productId, ProductUpdateRequest request);

    /**
     * Lấy chi tiết sản phẩm theo Slug (cho trang Product Detail)
     */
    ProductDetailResponse getProductBySlug(String slug);

    /**
     * Tìm kiếm và lọc sản phẩm (cho trang Listing)
     */
    Page<ProductSummaryResponse> searchProducts(String keyword, String categoryId, String brandId, Pageable pageable);

    /**
     * Xóa mềm sản phẩm
     */
    void deleteProduct(String productId);
    void deleteProductSku(String skuId);
    Page<ProductDetailResponse> getAllProducts(Pageable pageable);
    Page<ProductSummaryResponse> getSummaryProduct(Pageable pageable);
}
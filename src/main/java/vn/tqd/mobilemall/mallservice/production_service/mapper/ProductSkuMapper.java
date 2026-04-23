package vn.tqd.mobilemall.mallservice.production_service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductCreateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductUpdateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSkuResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductSku;

@Mapper(componentModel = "spring")
public interface ProductSkuMapper {

    // --- Entity -> Response ---
    @Mapping(source = "id", target = "skuId") // Map ID entity sang skuId DTO
    // 2. Map Tên sản phẩm từ bảng cha (Product)
    // Cú pháp: source = "tên_biến_quan_hệ.tên_trường_muốn_lấy"
    @Mapping(source = "product.name", target = "productName")
    @Mapping(source= "product.slug", target = "productSlug")
    @Mapping(source = "product.category.name", target = "categoryName")
    @Mapping(source = "product.brand.name", target = "brandName")
    @Mapping(source = "product.thumbnailUrl", target = "thumbnailUrl")
    ProductSkuResponse toResponse(ProductSku sku);

    // --- Create Request -> Entity ---
    // Lưu ý: Các trường như stockQuantity, price, specs tự động khớp tên
    @Mapping(target = "id", ignore = true)       // Tạo mới chưa có ID
    @Mapping(target = "version", ignore = true)  // Version tự khởi tạo
    @Mapping(target = "product", ignore = true)  // Gán product cha sau
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    ProductSku toEntity(ProductCreateRequest.SkuRequest request);

    // --- Update Request -> Entity ---
    // MapStruct có thể update đè lên entity cũ
    // @MappingTarget dùng để update vào object có sẵn thay vì tạo mới
    void updateEntityFromRequest(ProductUpdateRequest.SkuUpdateRequest request, @org.mapstruct.MappingTarget ProductSku sku);
}
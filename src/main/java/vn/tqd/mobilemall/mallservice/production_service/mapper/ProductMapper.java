package vn.tqd.mobilemall.mallservice.production_service.mapper;

import lombok.extern.slf4j.Slf4j;
import org.mapstruct.*;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductCreateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.ProductUpdateRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductDetailResponse;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSummaryResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.Product;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductImage;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductSku;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

// uses: Khai báo để dùng lại logic của SkuMapper và BrandMapper

@Mapper(componentModel = "spring", uses = {ProductSkuMapper.class, BrandMapper.class})
public interface ProductMapper {

    // ========================================================================
    // 1. Entity -> ProductDetailResponse (Full)
    // ========================================================================
    @Mapping(source = "category.name", target = "categoryName")
    @Mapping(source = "category.slug", target = "categorySlug")
    // Brand và SKUs sẽ tự động dùng BrandMapper và ProductSkuMapper nhờ khai báo 'uses'
    @Mapping(source = "images", target = "images", qualifiedByName = "mapProductImagesToStrings")
    ProductDetailResponse toDetailResponse(Product product);

    // ========================================================================
    // 2. Entity -> ProductSummaryResponse (Ngắn gọn)
    // ========================================================================
    @Mapping(source = "category.name", target = "categoryName")
    @Mapping(source = "brand.name", target = "brandName")

    @Mapping(target = "minPrice", ignore = true) // Sẽ tự tính toán ở @AfterMapping
    @BeanMapping(builder = @Builder(disableBuilder = true))
    ProductSummaryResponse toSummaryResponse(Product product);

    // ========================================================================
    // 3. Request -> Entity
    // ========================================================================
    // Lưu ý: Mapping Category và Brand từ ID (String) sang Entity nên làm ở Service
    // Ở đây ta chỉ map các field cơ bản, bỏ qua các quan hệ ID
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true) // Service sẽ gán
    @Mapping(target = "brand", ignore = true)    // Service sẽ gán
    @Mapping(target = "skus", ignore = true)     // Xử lý list SKU thủ công ở Service để đảm bảo logic
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Product toEntity(ProductCreateRequest request);

    // Update
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "brand", ignore = true)
    @Mapping(target = "skus", ignore = true) // List SKU update phức tạp, xử lý ở Service
    void updateProductFromRequest(ProductUpdateRequest request, @MappingTarget Product product);

    // ========================================================================
    // CUSTOM LOGIC (Helper Methods)
    // ========================================================================

    // Logic: Chuyển List<ProductImage> thành List<String> URL
    @Named("mapProductImagesToStrings")
    default List<String> mapProductImagesToStrings(List<ProductImage> images) {
        if (images == null) return Collections.emptyList();
        return images.stream()
                .map(ProductImage::getImageUrl)
                .collect(Collectors.toList());
    }

    // Logic: Tính toán giá thấp nhất sau khi map xong
    @AfterMapping
    default void calculateMinPrice(@MappingTarget ProductSummaryResponse response, Product product) {
        System.out.println("DEBUG CHECK - Product: " + product.getName());
        if (product.getSkus() != null && !product.getSkus().isEmpty()) {
            BigDecimal min = product.getSkus().stream()
                    .map(ProductSku::getPrice)
                    .min(Comparator.naturalOrder())
                    .orElse(BigDecimal.ZERO);
            response.setMinPrice(min);
        }
    }
}
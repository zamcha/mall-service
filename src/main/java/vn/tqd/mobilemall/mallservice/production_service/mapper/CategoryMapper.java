package vn.tqd.mobilemall.mallservice.production_service.mapper;

import org.mapstruct.*;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.CategoryRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.CategoryResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.Category;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    @Mapping(source = "parent.id", target = "parentId")
    @Mapping(target = "children", ignore = true) // Sẽ map thủ công nếu cần tree view
    CategoryResponse toResponse(Category category);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "level", ignore = true)
    @Mapping(target = "parent", ignore = true) // Xử lý ở Service
    @Mapping(target = "children", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Category toEntity(CategoryRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "level", ignore = true)
    @Mapping(target = "parent", ignore = true)
    @Mapping(target = "children", ignore = true)
    void updateEntity(@MappingTarget Category category, CategoryRequest request);
}
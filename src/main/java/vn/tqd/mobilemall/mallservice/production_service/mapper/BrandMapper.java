package vn.tqd.mobilemall.mallservice.production_service.mapper;

import org.mapstruct.*;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.BrandRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.BrandResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.Brand;

@Mapper(componentModel = "spring")
public interface BrandMapper {

    BrandResponse toResponse(Brand brand);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "products", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Brand toEntity(BrandRequest request);

    // Method mới: Dùng để update
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "products", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromRequest(BrandRequest request, @MappingTarget Brand brand);
}
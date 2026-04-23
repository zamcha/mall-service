package vn.tqd.mobilemall.mallservice.promotion_service.mapper;

import org.mapstruct.*;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.FlashSaleItemResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.FlashSaleResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSale;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSaleItem;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface FlashSaleMapper {

    // 1. Map Entity cha (FlashSale) -> Response
    // MapStruct đủ thông minh để biết cần dùng hàm toItemResponseList cho list items
    @Mapping(source = "items", target = "items")
    FlashSaleResponse toResponse(FlashSale flashSale);

    // 2. Map Entity con (FlashSaleItem) -> Response
    FlashSaleItemResponse toItemResponse(FlashSaleItem item);

    // 3. Map List Entity -> List Response
    List<FlashSaleResponse> toResponseList(List<FlashSale> flashSales);

    // ---------------------------------------------------------
    // CUSTOM LOGIC: Tính toán số lượng còn lại (Available)
    // ---------------------------------------------------------
    @AfterMapping
    default void calculateAvailableQuantity(@MappingTarget FlashSaleItemResponse response, FlashSaleItem item) {
        if (item.getTotalQuantity() != null && item.getSoldQuantity() != null) {
            int remaining = item.getTotalQuantity() - item.getSoldQuantity();
            response.setAvailableQuantity(Math.max(remaining, 0)); // Đảm bảo không âm
        }
    }
}
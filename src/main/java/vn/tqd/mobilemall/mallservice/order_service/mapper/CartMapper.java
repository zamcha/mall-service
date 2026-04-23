package vn.tqd.mobilemall.mallservice.order_service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.*;
import vn.tqd.mobilemall.mallservice.order_service.entity.*;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CartMapper {

    // --- CART ---
    // Mapping cơ bản, các trường như productName, price sẽ được Service điền sau
    @Mapping(target = "productName", ignore = true)
    @Mapping(target = "thumbnailUrl", ignore = true)
    @Mapping(target = "price", ignore = true)
    @Mapping(target = "subTotal", ignore = true)
    @Mapping(target = "skuDescription", ignore = true)
    CartItemResponse toCartItemResponse(CartItem item);

    @Mapping(target = "items", source = "cartItems")
    @Mapping(target = "totalQuantity", ignore = true) // Service tính
    @Mapping(target = "totalPrice", ignore = true)    // Service tính
    CartResponse toCartResponse(Cart cart);

}
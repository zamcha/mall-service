package vn.tqd.mobilemall.mallservice.order_service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.*;
import vn.tqd.mobilemall.mallservice.order_service.entity.*;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    // --- ORDER ---
    OrderItemResponse toOrderItemResponse(OrderItem item);
    List<OrderItemResponse> toOrderItemResponse(List<OrderItem> items);

    @Mapping(target = "items", source = "orderItems")
    @Mapping(source = "originalAmount", target = "originalAmount")
    @Mapping(source = "discountAmount", target = "discountAmount")
    @Mapping(source = "finalAmount", target = "finalAmount")
    @Mapping(source = "voucherCode", target = "voucherCode")
    // Map trường totalAmount cũ (để frontend cũ không lỗi) bằng giá cuối cùng
    @Mapping(source = "finalAmount", target = "totalAmount")
    OrderResponse toOrderResponse(Order order);
}
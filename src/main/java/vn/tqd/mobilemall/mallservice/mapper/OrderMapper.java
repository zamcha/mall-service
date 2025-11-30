package vn.tqd.mobilemall.mallservice.mapper;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import vn.tqd.mobilemall.mallservice.dto.request.OrderRequest;
import vn.tqd.mobilemall.mallservice.dto.response.OrderResponse;
import vn.tqd.mobilemall.mallservice.entity.Order;

import java.util.UUID;
// "uses": Khai báo để nó biết đường dùng OrderItemMapper cho cái List<Items>
@Mapper(componentModel = "spring", uses = {OrderItemMapper.class})
public interface OrderMapper {

    // --- INPUT: Request -> Entity ---
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "totalAmount", ignore = true) // Sẽ tính toán sau trong Service
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "status", constant = "0") // Mặc định Pending
    @Mapping(target = "orderSn", expression = "java(java.util.UUID.randomUUID().toString())") // Tự sinh mã đơn
    @Mapping(target = "items", source = "items") // Tự động gọi OrderItemMapper cho từng phần tử
    Order toEntity(OrderRequest request);

    // --- OUTPUT: Entity -> Response ---
    // MapStatusToString: Bạn có thể viết logic convert số ra chữ ở đây hoặc dùng @Named
    @Mapping(target = "orderId", source = "id")
    OrderResponse toResponse(Order order);

    // --- QUAN TRỌNG: Gắn kết quan hệ 2 chiều (Cha - Con) ---
// Sau khi map xong dữ liệu, chạy hàm này để gán 'order' vào từng 'item'
    @AfterMapping
    default void linkItems(@MappingTarget Order order) {
        if (order.getItems() != null) {
            order.getItems().forEach(item -> item.setOrder(order));
        }
    }
}

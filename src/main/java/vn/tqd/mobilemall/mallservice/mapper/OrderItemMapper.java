package vn.tqd.mobilemall.mallservice.mapper;

import vn.tqd.mobilemall.mallservice.dto.request.OrderItemRequest;
import vn.tqd.mobilemall.mallservice.entity.OrderItem;
import vn.tqd.mobilemall.mallservice.entity.Production;
import vn.tqd.mobilemall.mallservice.repository.ProductRepository;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(componentModel = "spring")
public abstract class OrderItemMapper {

    @Autowired
    private ProductRepository productRepository;

    // Map từ DTO -> Entity
    // Chúng ta ignore "order" vì sẽ set nó ở bên OrderMapper (sau khi có object Order cha)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "order", ignore = true)
    @Mapping(target = "productPrice", expression = "java(getProduct(request.getProductId()).getPrice())")
    @Mapping(target = "productName", expression = "java(getProduct(request.getProductId()).getName())")
    public abstract OrderItem toEntity(OrderItemRequest request);

    // Hàm phụ trợ để tìm Product (Tránh viết code lặp lại)
    protected Production getProduct(Integer id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm ID: " + id));
    }
}

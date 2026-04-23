package vn.tqd.mobilemall.mallservice.order_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.order_service.entity.CartItem;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    // Có thể thêm hàm xóa item trong cart
    void deleteByCartId(String cartId);
}
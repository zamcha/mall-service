package vn.tqd.mobilemall.mallservice.order_service.service;

import vn.tqd.mobilemall.mallservice.order_service.dto.request.AddToCartRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.request.UpdateCartItemRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.CartResponse;
import vn.tqd.mobilemall.mallservice.utils.UserCurrent;

public interface CartService {
    CartResponse getMyCart(UserCurrent userCurrent); // Lấy giỏ hàng của user đang đăng nhập
    void addToCart(AddToCartRequest request, UserCurrent userCurrent); // Thêm món mới
    void updateCartItem(Long itemId, UpdateCartItemRequest request); // Tăng giảm số lượng, tick chọn
    void removeCartItem(Long itemId); // Xóa 1 món
    void clearCart(UserCurrent userCurrent); // Xóa sạch giỏ
}
package vn.tqd.mobilemall.mallservice.order_service.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.tqd.mobilemall.mallservice.order_service.dto.request.PlaceOrderRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.OrderResponse;
import vn.tqd.mobilemall.mallservice.utils.UserCurrent;

import java.util.List;

public interface OrderService {
    String placeOrder(PlaceOrderRequest request, UserCurrent userCurrent); // Đặt hàng -> Trả về Order ID
    OrderResponse getOrderById(String orderId,UserCurrent userCurrent, List<String> roles);
    Page<OrderResponse> getMyOrders(Pageable pageable, UserCurrent userCurrent);
    void cancelOrder(String orderId, String reason, UserCurrent userCurrent);
}
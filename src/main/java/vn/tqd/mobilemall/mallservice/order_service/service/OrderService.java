package vn.tqd.mobilemall.mallservice.order_service.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.tqd.mobilemall.mallservice.order_service.dto.request.PlaceOrderRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.OrderResponse;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.PlaceOrderResponse;
import vn.tqd.mobilemall.mallservice.order_service.entity.Order;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.OrderStatus;
import vn.tqd.mobilemall.mallservice.utils.UserCurrent;

import java.util.List;

public interface OrderService {
    PlaceOrderResponse placeOrder(PlaceOrderRequest request, UserCurrent userCurrent, HttpServletRequest httpRequest);
    OrderResponse getOrderById(String orderId,UserCurrent userCurrent, List<String> roles);
    Page<OrderResponse> getMyOrders(OrderStatus status,Pageable pageable, UserCurrent userCurrent);
    void cancelOrder(String orderId, String reason, UserCurrent userCurrent);
    // 1. Admin lấy tất cả đơn hàng (có thể lọc theo status)
    Page<OrderResponse> getAllOrders(OrderStatus status, String keyword, Pageable pageable);
    void scanAndCancelTimeoutOrders();
    void cancelTimeoutOrderInternal(Order order);
}
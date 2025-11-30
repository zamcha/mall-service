package vn.tqd.mobilemall.mallservice.service;

import vn.tqd.mobilemall.mallservice.dto.request.OrderRequest;
import vn.tqd.mobilemall.mallservice.dto.response.OrderResponse;

public interface OrderService {
    OrderResponse placeOrder(OrderRequest request);
}

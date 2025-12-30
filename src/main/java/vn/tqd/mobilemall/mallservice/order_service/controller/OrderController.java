package vn.tqd.mobilemall.mallservice.order_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import vn.tqd.mobilemall.common.api.response.ApiResponse;
import vn.tqd.mobilemall.mallservice.order_service.dto.request.PlaceOrderRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.OrderResponse;
import vn.tqd.mobilemall.mallservice.order_service.service.OrderService;
import vn.tqd.mobilemall.mallservice.utils.SecurityUtils;
import vn.tqd.mobilemall.mallservice.utils.UserCurrent;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Order Controller", description = "API quản lý Đơn hàng")
public class OrderController {

    private final OrderService orderService;

    @PreAuthorize("hasRole( 'USER')")
    @Operation(summary = "Đặt hàng (Checkout)")
    @PostMapping
    public ResponseEntity<ApiResponse<String>> placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        UserCurrent userCurrent = SecurityUtils.getCurrentUser();
        String orderId = orderService.placeOrder(request, userCurrent);

        // Trả về 201 Created cùng ID đơn hàng
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(orderId));
    }

    @PreAuthorize("hasAnyRole( 'USER','ADMIN')")
    @Operation(summary = "Xem chi tiết đơn hàng")
    @GetMapping("/orders/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderById(@PathVariable String id) {
        UserCurrent user = SecurityUtils.getCurrentUser();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Jwt jwt = (Jwt) authentication.getPrincipal();
        List<String> roles = jwt.getClaimAsStringList("roles");
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderById(id,user,roles)));
    }

    @PreAuthorize("hasRole( 'USER')")
    @Operation(summary = "Xem lịch sử mua hàng của tôi")
    @GetMapping
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getMyOrders(
            @ParameterObject
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        UserCurrent userCurrent = SecurityUtils.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(orderService.getMyOrders(pageable, userCurrent)));
    }
}
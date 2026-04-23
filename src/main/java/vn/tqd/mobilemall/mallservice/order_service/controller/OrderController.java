package vn.tqd.mobilemall.mallservice.order_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
import vn.tqd.mobilemall.mallservice.order_service.dto.response.PlaceOrderResponse;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.OrderStatus;
import vn.tqd.mobilemall.mallservice.order_service.service.OrderService;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentTransactionResponse;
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
    public ResponseEntity<ApiResponse<PlaceOrderResponse>> placeOrder(@Valid @RequestBody PlaceOrderRequest request, HttpServletRequest httpRequest) {
        UserCurrent userCurrent = SecurityUtils.getCurrentUser();


        // Trả về 201 Created cùng ID đơn hàng
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(orderService.placeOrder(request, userCurrent,httpRequest)));
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    @Operation(summary = "Xem chi tiết đơn hàng")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderById(@PathVariable String id) {
        UserCurrent user = SecurityUtils.getCurrentUser();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Jwt jwt = (Jwt) authentication.getPrincipal();
        List<String> roles = jwt.getClaimAsStringList("roles");
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderById(id,user,roles)));
    }

    @Operation(summary = "Xem lịch sử mua hàng của tôi")
    @GetMapping("/my-orders") // Đổi path cho rõ ràng
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getMyOrders(
            @RequestParam(required = false) OrderStatus status,
            @ParameterObject
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        UserCurrent userCurrent = SecurityUtils.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(orderService.getMyOrders(status,pageable, userCurrent)));
    }
    @Operation(summary = "User tự hủy đơn hàng (Khi chưa giao)")
    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<Void>> cancelOrder(@PathVariable String id, @RequestParam @NotBlank String reason) {
        UserCurrent userCurrent = SecurityUtils.getCurrentUser();
        orderService.cancelOrder(id, reason,userCurrent); // Service cần check quyền sở hữu
        return ResponseEntity.ok(ApiResponse.success(null));
    }
    // ==================== ADMIN/MANAGER API ====================

    @Operation(summary = "Quản lý: Xem tất cả đơn hàng")
    @GetMapping("/manage")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getAllOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        // Tạo đối tượng Pageable
        Sort sort = direction.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<OrderResponse> result = orderService.getAllOrders(status, keyword, pageable);

        return ResponseEntity.ok(ApiResponse.success(orderService.getAllOrders(status,keyword, pageable)));
    }
}
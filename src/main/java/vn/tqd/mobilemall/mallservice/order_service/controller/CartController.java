package vn.tqd.mobilemall.mallservice.order_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.tqd.mobilemall.common.api.response.ApiResponse;
import vn.tqd.mobilemall.mallservice.order_service.dto.request.AddToCartRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.request.UpdateCartItemRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.CartResponse;
import vn.tqd.mobilemall.mallservice.order_service.service.CartService;
import vn.tqd.mobilemall.mallservice.utils.SecurityUtils;
import vn.tqd.mobilemall.mallservice.utils.UserCurrent;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
@Tag(name = "Cart Controller", description = "API quản lý Giỏ hàng")
public class CartController {

    private final CartService cartService;

    @PreAuthorize("hasRole( 'USER')")
    @Operation(summary = "Lấy giỏ hàng của tôi")
    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getMyCart() {
        UserCurrent userCurrent = SecurityUtils.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(cartService.getMyCart(userCurrent)));
    }

    @PreAuthorize("hasRole( 'USER')")
    @Operation(summary = "Thêm sản phẩm vào giỏ")
    @PostMapping("/add")
    public ResponseEntity<ApiResponse<Void>> addToCart(@Valid @RequestBody AddToCartRequest request) {
        UserCurrent userCurrent = SecurityUtils.getCurrentUser();
        cartService.addToCart(request,userCurrent);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PreAuthorize("hasRole( 'USER')")
    @Operation(summary = "Cập nhật số lượng hoặc chọn mua")
    @PutMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<Void>> updateCartItem(
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        cartService.updateCartItem(itemId, request);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PreAuthorize("hasRole( 'USER')")
    @Operation(summary = "Xóa 1 món khỏi giỏ")
    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<Void>> removeCartItem(@PathVariable Long itemId) {
        cartService.removeCartItem(itemId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PreAuthorize("hasRole( 'USER')")
    @Operation(summary = "Xóa sạch giỏ hàng")
    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> clearCart() {
        UserCurrent userCurrent = SecurityUtils.getCurrentUser();
        cartService.clearCart(userCurrent);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
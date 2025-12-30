package vn.tqd.mobilemall.mallservice.order_service.service.impls;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.order_service.dto.request.AddToCartRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.request.UpdateCartItemRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.CartItemResponse;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.CartResponse;
import vn.tqd.mobilemall.mallservice.order_service.entity.Cart;
import vn.tqd.mobilemall.mallservice.order_service.entity.CartItem;
import vn.tqd.mobilemall.mallservice.order_service.mapper.CartMapper;
import vn.tqd.mobilemall.mallservice.order_service.repository.CartItemRepository;
import vn.tqd.mobilemall.mallservice.order_service.repository.CartRepository;
import vn.tqd.mobilemall.mallservice.order_service.service.CartService;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductSku;
import vn.tqd.mobilemall.mallservice.production_service.repository.ProductSkuRepository;
import vn.tqd.mobilemall.mallservice.utils.SecurityUtils;
import vn.tqd.mobilemall.mallservice.utils.UserCurrent;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductSkuRepository productSkuRepository; // Gọi sang module Production
    private final CartMapper cartMapper;

       @Override
    public void addToCart(AddToCartRequest request, UserCurrent userCurrent) {
            // 1. Tìm hoặc tạo giỏ hàng mới
        Cart cart = cartRepository.findByUserId(userCurrent.getUserID())
                .orElseGet(() -> {
                    Cart newCart = Cart.builder().userId(userCurrent.getUserID()).build();
                    return cartRepository.save(newCart);
                });

        // 2. Kiểm tra sản phẩm có tồn tại không
        ProductSku sku = productSkuRepository.findById(request.getSkuId())
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));

        // 3. Kiểm tra xem món này đã có trong giỏ chưa
        Optional<CartItem> existingItem = cart.getCartItems().stream()
                .filter(item -> item.getSkuId().equals(request.getSkuId()))
                .findFirst();

        if (existingItem.isPresent()) {
            // Nếu có rồi -> Cộng dồn số lượng
            CartItem item = existingItem.get();
            item.setQuantity(item.getQuantity() + request.getQuantity());
            cartItemRepository.save(item);
        } else {
            // Nếu chưa -> Tạo mới
            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .skuId(request.getSkuId())
                    .quantity(request.getQuantity())
                    .isSelected(true)
                    .build();
            cartItemRepository.save(newItem);
        }
    }

    @Override
    public CartResponse getMyCart(UserCurrent userCurrent) {

        Cart cart = cartRepository.findByUserId(userCurrent.getUserID())
                .orElse(Cart.builder().userId(userCurrent.getUserID()).build()); // Trả về giỏ rỗng nếu chưa có

        // Map Entity sang DTO sơ bộ
        CartResponse response = cartMapper.toCartResponse(cart);

        // --- LOGIC QUAN TRỌNG: ENRICH DỮ LIỆU ---
        // Giỏ hàng DB chỉ có ID, giờ phải lấy Tên, Ảnh, Giá từ bảng ProductSku
        BigDecimal grandTotal = BigDecimal.ZERO;
        int totalQty = 0;

        List<CartItemResponse> enrichedItems = new ArrayList<>();

        if (response.getItems() != null) {
            for (CartItemResponse itemDTO : response.getItems()) {
                // Tìm thông tin SKU
                Optional<ProductSku> skuOpt = productSkuRepository.findById(itemDTO.getSkuId());

                if (skuOpt.isPresent()) {
                    ProductSku sku = skuOpt.get();
                    // Điền thông tin vào DTO
                    itemDTO.setProductName(sku.getProduct().getName()); // Lấy tên cha
                    itemDTO.setThumbnailUrl(sku.getImageUrl());
                    itemDTO.setPrice(sku.getPrice()); // Lấy giá hiện tại
                    itemDTO.setSkuDescription(sku.getSkuCode()); // Hoặc convert Map specs ra chuỗi

                    // Tính thành tiền
                    BigDecimal subTotal = sku.getPrice().multiply(BigDecimal.valueOf(itemDTO.getQuantity()));
                    itemDTO.setSubTotal(subTotal);

                    // Nếu item được tick chọn -> Cộng vào tổng giỏ hàng
                    if (Boolean.TRUE.equals(itemDTO.getIsSelected())) {
                        grandTotal = grandTotal.add(subTotal);
                        totalQty += itemDTO.getQuantity();
                    }
                    enrichedItems.add(itemDTO);
                }
            }
        }

        response.setItems(enrichedItems);
        response.setTotalPrice(grandTotal);
        response.setTotalQuantity(totalQty);

        return response;
    }

    @Override
    public void updateCartItem(Long itemId, UpdateCartItemRequest request) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Món hàng không tồn tại"));

        // Update logic
        if (request.getQuantity() != null) item.setQuantity(request.getQuantity());
        if (request.getIsSelected() != null) item.setIsSelected(request.getIsSelected());

        cartItemRepository.save(item);
    }

    @Override
    public void removeCartItem(Long itemId) {
        cartItemRepository.deleteById(itemId);
    }

    @Override
    public void clearCart(UserCurrent userCurrent) {
        Cart cart = cartRepository.findByUserId(userCurrent.getUserID())
                .orElseThrow(() -> new ResourceNotFoundException("Giỏ hàng không tồn tại"));
        cart.getCartItems().clear(); // OrphanRemoval sẽ tự xóa items trong DB
        cartRepository.save(cart);
    }
}
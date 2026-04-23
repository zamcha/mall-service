package vn.tqd.mobilemall.mallservice.order_service.service.impls;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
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
import vn.tqd.mobilemall.mallservice.production_service.entity.Product;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductSku;
import vn.tqd.mobilemall.mallservice.production_service.repository.ProductSkuRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSaleItem;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;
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
    @Lazy
    @Autowired
    private  FlashSaleService flashSaleService;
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
                .orElse(Cart.builder().userId(userCurrent.getUserID()).build());

        // Map Entity sang DTO sơ bộ (lúc này DTO chưa có tên, giá, ảnh...)
        CartResponse response = cartMapper.toCartResponse(cart);

        BigDecimal grandTotal = BigDecimal.ZERO;
        int totalQty = 0;

        List<CartItemResponse> enrichedItems = new ArrayList<>();

        if (response.getItems() != null) {
            for (CartItemResponse itemDTO : response.getItems()) {
                // 1. Tìm thông tin SKU gốc từ DB
                Optional<ProductSku> skuOpt = productSkuRepository.findById(itemDTO.getSkuId());

                if (skuOpt.isPresent()) {
                    ProductSku sku = skuOpt.get();
                    Product product = sku.getProduct();

                    // 2. Điền thông tin cơ bản (Tĩnh)
                    itemDTO.setProductName(product.getName());
                    itemDTO.setThumbnailUrl(sku.getImageUrl());
                    itemDTO.setSlug(product.getSlug());
                    itemDTO.setSkuDescription(sku.getSkuCode()); // Hoặc convert Map specs

                    // Set tồn kho thực tế để Frontend biết đường disable nút tăng số lượng
                    itemDTO.setStockQuantity(sku.getStockQuantity());

                    // Set giá gốc (Luôn là giá niêm yết của SKU)
                    itemDTO.setOriginalPrice(sku.getPrice());

                    // 3. --- LOGIC FLASH SALE (ĐỘNG) ---
                    BigDecimal finalPrice = sku.getPrice(); // Mặc định là giá gốc

                    // Gọi service kiểm tra xem SKU này có đang Flash Sale không
                    FlashSaleItem fsItem = flashSaleService.getActiveFlashSaleItem(sku.getId());

                    if (fsItem != null) {
                        // A. Có Flash Sale -> Ghi đè giá & Đánh dấu
                        itemDTO.setFlashSale(true);
                        itemDTO.setFlashSaleId(fsItem.getFlashSale().getId());

                        finalPrice = fsItem.getSalePrice(); // Lấy giá Sale
                    } else {
                        // B. Không có -> Giữ nguyên
                        itemDTO.setFlashSale(false);
                        itemDTO.setFlashSaleId(null);
                    }

                    // 4. Set giá bán cuối cùng (Giá hiển thị màu đỏ)
                    itemDTO.setPrice(finalPrice);

                    // 5. Tính thành tiền (Dựa trên giá FINAL)
                    BigDecimal subTotal = finalPrice.multiply(BigDecimal.valueOf(itemDTO.getQuantity()));
                    itemDTO.setSubTotal(subTotal);

                    // 6. Cộng dồn tổng giỏ hàng (Chỉ tính item được tick chọn)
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
    };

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
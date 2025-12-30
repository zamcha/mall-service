package vn.tqd.mobilemall.mallservice.order_service.service.impls;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.tqd.mobilemall.mallservice.client.NotificationClient;
import vn.tqd.mobilemall.mallservice.client.ShipmentClient;
import vn.tqd.mobilemall.mallservice.client.ShipmentClientSync;
import vn.tqd.mobilemall.mallservice.client.payload.NotificationRequest;
import vn.tqd.mobilemall.mallservice.client.payload.ShipmentRequest;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.order_service.dto.request.PlaceOrderRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.OrderResponse;
import vn.tqd.mobilemall.mallservice.order_service.entity.Cart;
import vn.tqd.mobilemall.mallservice.order_service.entity.CartItem;
import vn.tqd.mobilemall.mallservice.order_service.entity.Order;
import vn.tqd.mobilemall.mallservice.order_service.entity.OrderItem;

import vn.tqd.mobilemall.mallservice.order_service.entity.enums.OrderStatus;
import vn.tqd.mobilemall.mallservice.order_service.mapper.OrderMapper;
import vn.tqd.mobilemall.mallservice.order_service.repository.CartRepository;
import vn.tqd.mobilemall.mallservice.order_service.repository.OrderRepository;
import vn.tqd.mobilemall.mallservice.order_service.service.OrderService;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductSku;
import vn.tqd.mobilemall.mallservice.production_service.repository.ProductSkuRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSaleItem;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;
import vn.tqd.mobilemall.mallservice.promotion_service.service.VoucherService;
import vn.tqd.mobilemall.mallservice.utils.UserCurrent;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductSkuRepository productSkuRepository;
    private final OrderMapper orderMapper;
    private final NotificationClient notificationClient;
    private final ShipmentClient shipmentClient;
    private final VoucherService voucherService;
    private final FlashSaleService flashSaleService;
    private final ShipmentClientSync shipmentClientSync;

    @Override
    public String placeOrder(PlaceOrderRequest request, UserCurrent userCurrent) {

        // 1. Lấy giỏ hàng của user
        Cart cart = cartRepository.findByUserId(userCurrent.getUserID())
                .orElseThrow(() -> new ResourceNotFoundException("Giỏ hàng trống"));

        // 2. Lọc các item được chọn để thanh toán
        List<CartItem> selectedItems = cart.getCartItems().stream()
                .filter(CartItem::getIsSelected)
                .collect(Collectors.toList());

        if (selectedItems.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 sản phẩm để thanh toán");
        }

        // 3. Khởi tạo các biến tính toán
        BigDecimal originalTotal = BigDecimal.ZERO;  // Tổng tiền theo giá niêm yết (Gốc)
        BigDecimal finalTotal = BigDecimal.ZERO;     // Tổng tiền thực tế các món (Sau khi áp Flash Sale)
        List<OrderItem> orderItems = new ArrayList<>();

        // Khởi tạo Order tạm thời (chưa có ID, chưa save)
        Order order = Order.builder()
                .userId(userCurrent.getUserID())
                .orderCode(generateOrderCode())
                .status(OrderStatus.PENDING)
                .paymentMethod(request.getPaymentMethod())
                .receiverInfo(request.getReceiverInfo())
                .note(request.getNote())
                .originalAmount(BigDecimal.ZERO)
                .discountAmount(BigDecimal.ZERO)
                .finalAmount(BigDecimal.ZERO)
                .build();

        // 4. Duyệt qua từng sản phẩm để tính giá và trừ kho
        for (CartItem cartItem : selectedItems) {
            ProductSku sku = productSkuRepository.findById(cartItem.getSkuId())
                    .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không còn tồn tại: " + cartItem.getSkuId()));

            // --- A. TÍNH GIÁ GỐC (Sửa lỗi original_amount = 0) ---
            BigDecimal itemOriginalPrice = sku.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            originalTotal = originalTotal.add(itemOriginalPrice);
            // Khởi tạo biến lưu ID tạm
            String appliedFlashSaleItemId = null;

            // --- B. XỬ LÝ FLASH SALE ---
            BigDecimal priceToUse = sku.getPrice(); // Mặc định dùng giá gốc
            FlashSaleItem fsItem = flashSaleService.getActiveFlashSaleItem(sku.getId());

            if (fsItem != null) {
                // Nếu có Flash Sale -> Dùng giá Sale
                priceToUse = fsItem.getSalePrice();

                // Trừ "kho ảo" (suất bán) của Flash Sale
                flashSaleService.increaseSoldQuantity(fsItem.getId(), cartItem.getQuantity());
            }

            // --- C. TRỪ TỒN KHO VẬT LÝ (Đã xóa đoạn code lặp) ---
            if (sku.getStockQuantity() < cartItem.getQuantity()) {
                throw new IllegalArgumentException("Sản phẩm " + sku.getProduct().getName() + " không đủ hàng trong kho");
            }
            sku.setStockQuantity(sku.getStockQuantity() - cartItem.getQuantity());
            productSkuRepository.save(sku);

            // --- D. TÍNH FINAL TOTAL (Tổng tiền theo giá đang áp dụng) ---
            BigDecimal subTotal = priceToUse.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            finalTotal = finalTotal.add(subTotal);

            // Tạo OrderItem snapshot
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .skuId(sku.getId())
                    .productName(sku.getProduct().getName())
                    .skuInfo(sku.getSpecs())
                    .thumbnailUrl(sku.getImageUrl())
                    .price(priceToUse)          // Lưu giá thực tế mua (Sale hoặc Gốc)
                    .quantity(cartItem.getQuantity())
                    .flashSaleItemId(appliedFlashSaleItemId)
                    .subTotal(subTotal)
                    .build();

            orderItems.add(orderItem);
        }

        // 5. Gán thông tin vào Order và Lưu LẦN 1 (để sinh ID)
        order.setOrderItems(orderItems);
        order.setOriginalAmount(originalTotal); // Giá gốc (Trước giảm giá bất kỳ cái gì)

        // Tạm thời finalAmount là tổng tiền các món (đã trừ Flash Sale nếu có)
        order.setFinalAmount(finalTotal);
        order.setTotalAmount(finalTotal); // Giữ tương thích ngược nếu cần

        Order savedOrder = orderRepository.save(order);

        // 6. --- XỬ LÝ VOUCHER ---
        if (request.getVoucherCode() != null && !request.getVoucherCode().isBlank()) {
            try {
                // Gọi VoucherService.
                // LƯU Ý: Truyền 'finalTotal' (giá sau Flash Sale) để Voucher tính toán chính xác hơn.
                BigDecimal discount = voucherService.useVoucher(
                        request.getVoucherCode(),
                        userCurrent.getUserID(),
                        savedOrder.getId(),
                        finalTotal               // <-- Dùng giá trị thực tế để áp mã
                );

                // Cập nhật lại Order
                savedOrder.setVoucherCode(request.getVoucherCode());
                savedOrder.setDiscountAmount(discount);

                // Tính lại Final Amount: (Giá sau Flash Sale) - (Voucher)
                BigDecimal finalPriceAfterVoucher = finalTotal.subtract(discount);
                if (finalPriceAfterVoucher.compareTo(BigDecimal.ZERO) < 0) {
                    finalPriceAfterVoucher = BigDecimal.ZERO;
                }

                savedOrder.setFinalAmount(finalPriceAfterVoucher);
                savedOrder.setTotalAmount(finalPriceAfterVoucher);

                // Lưu LẦN 2: Cập nhật giá voucher vào DB
                savedOrder = orderRepository.save(savedOrder);

            } catch (Exception e) {
                // Nếu áp dụng voucher lỗi (hết hạn, ko đủ điều kiện) -> Rollback toàn bộ
                throw new IllegalArgumentException("Lỗi áp dụng voucher: " + e.getMessage());
            }
        }

        // 7. Xóa các món đã mua khỏi giỏ hàng
        cart.getCartItems().removeAll(selectedItems);
        cartRepository.save(cart);

        // 8. Gửi Notification (Async qua RabbitMQ)
        try {
            NotificationRequest notiRequest = NotificationRequest.builder()
                    .userId(savedOrder.getUserId())
                    .email(userCurrent.getEmail())
                    .title("Đặt hàng thành công")
                    .content("Đơn hàng " + savedOrder.getOrderCode() + " đã được tạo. Tổng thanh toán: " + savedOrder.getFinalAmount())
                    .type("ORDER_SUCCESS")
                    .build();
            notificationClient.sendNotification(notiRequest);
        } catch (Exception e) {
            log.error("Lỗi gửi thông báo: {}", e.getMessage());
            // Không throw exception ở đây để tránh rollback đơn hàng chỉ vì lỗi gửi noti
        }

        // 9. Tạo Shipment (Async qua RabbitMQ hoặc Feign)
        try {
            ShipmentRequest shipRequest = ShipmentRequest.builder()
                    .orderId(savedOrder.getId())
                    .codAmount(savedOrder.getFinalAmount()) // Thu hộ bằng số tiền khách phải trả cuối cùng
                    .receiverInfo(savedOrder.getReceiverInfo())
                    .note(savedOrder.getNote())
                    .build();
            shipmentClient.createShipment(shipRequest);
        } catch (Exception e) {
            log.error("Lỗi tạo vận đơn: {}", e.getMessage());
            // Tùy nghiệp vụ: Có thể throw lỗi hoặc log lại để xử lý sau (Job quét đơn lỗi shipment)
        }

        return savedOrder.getId();
    }

    @Override
    public OrderResponse getOrderById(String orderId, UserCurrent userCurrent, List<String> roles) {
        // 1. Tìm đơn hàng
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại"));

        // 2. Kiểm tra quyền truy cập
        boolean isAdmin = roles.contains("ADMIN");
        boolean isOwner = order.getUserId().equals(userCurrent.getUserID());

        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("Bạn không có quyền xem đơn hàng này");
        }

        // 3. Trả về response
        return orderMapper.toOrderResponse(order);
    }


    @Override
    public Page<OrderResponse> getMyOrders(Pageable pageable, UserCurrent userCurrent) {
        return orderRepository.findByUserId(userCurrent.getUserID(), pageable)
                .map(orderMapper::toOrderResponse);
    }

    @Override
    @Transactional
    public void cancelOrder(String orderId, String reason, UserCurrent userCurrent) {
        // 1. Tìm đơn hàng
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại"));

        // 2. Kiểm tra quyền (Chỉ chủ đơn hàng hoặc Admin mới được hủy)
        if (!order.getUserId().equals(userCurrent.getUserID())) {
            throw new IllegalArgumentException("Bạn không có quyền hủy đơn hàng này");
        }

        // 3. Kiểm tra trạng thái (Chỉ cho hủy khi đang PENDING )
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.PAID) {
            throw new IllegalArgumentException("Đơn hàng đã được vận chuyển hoặc hoàn tất, không thể hủy!");
        }
        // --- 2. HỦY SHIPMENT: Dùng SYNC (An toàn) ---
        try {
            // Gọi trực tiếp để biết kết quả ngay
            shipmentClientSync.cancelShipment(orderId);

        } catch (FeignException e) {
            // Nếu bên kia trả về 400 Bad Request (Ví dụ: Đã đi giao)
            if (e.status() == 400) {
                throw new IllegalStateException("Không thể hủy đơn vì shipper đang đi giao!");
            }
            // Nếu lỗi 404 (Chưa tạo vận đơn) thì bỏ qua, cho phép hủy Order
            if (e.status() != 404) {
                throw e; // Các lỗi khác thì ném ra
            }
        }

        // 1. HOÀN KHO VÀ FLASH SALE
        for (OrderItem item : order.getOrderItems()) {
            // A. Hoàn kho vật lý (ProductSku)
            ProductSku sku = productSkuRepository.findById(item.getSkuId()).orElse(null);
            if (sku != null) {
                sku.setStockQuantity(sku.getStockQuantity() + item.getQuantity());
                productSkuRepository.save(sku);
            }

            // B. Hoàn suất Flash Sale (Logic mới thêm)
            if (item.getFlashSaleItemId() != null) {
                flashSaleService.restoreSoldQuantity(item.getFlashSaleItemId(), item.getQuantity());
            }
        }

        // 5. --- HOÀN VOUCHER (Nếu có dùng) ---
        if (order.getVoucherCode() != null) {
            try {
                voucherService.revertVoucher(order.getVoucherCode(), order.getUserId(), order.getId());
            } catch (Exception e) {
                log.error("Lỗi hoàn voucher đơn {}: {}", orderId, e.getMessage());
                // Có thể bỏ qua lỗi này để ưu tiên hủy đơn thành công
            }
        }


        // 6. Cập nhật trạng thái đơn
        order.setStatus(OrderStatus.CANCELLED);
        order.setNote(order.getNote() + " | Lý do hủy: " + reason);

        orderRepository.save(order);

        // 7. Gửi thông báo hủy (Notification) - Tương tự lúc đặt hàng
        try {
            NotificationRequest notiRequest = NotificationRequest.builder()
                    .userId(order.getUserId())
                    .email(userCurrent.getEmail())
                    .title("Hủy đơn hàng thành công!")
                    .content("Đơn hàng " + order.getOrderCode() + " đã được hủy. Tổng tiền hoàn trả: " + order.getFinalAmount())
                    .type("ORDER_SUCCESS")
                    .build();
            notificationClient.sendNotification(notiRequest);
        } catch (Exception e) {
            log.error("Lỗi gửi thông báo: {}", e.getMessage());
            // Không throw exception ở đây để tránh rollback đơn hàng chỉ vì lỗi gửi noti
        }
    }

    private String generateOrderCode() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        String datePart = now.format(formatter);
        // Random 4 số cuối để tránh trùng lặp
        long randomPart = System.currentTimeMillis() % 10000;
        return "ORD-" + datePart + "-" + String.format("%04d", randomPart);
    }
}
package vn.tqd.mobilemall.mallservice.order_service.service.impls;

import feign.FeignException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired; // Cần import cái này
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import vn.tqd.mobilemall.mallservice.client.NotificationClient;
import vn.tqd.mobilemall.mallservice.client.ShipmentClient;
import vn.tqd.mobilemall.mallservice.client.ShipmentClientSync;
import vn.tqd.mobilemall.mallservice.client.UpdateStockAsync;
import vn.tqd.mobilemall.mallservice.client.payload.NotificationRequest;
import vn.tqd.mobilemall.mallservice.client.payload.ShipmentRequest;
import vn.tqd.mobilemall.mallservice.client.payload.UpdateStockProductSku;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.order_service.dto.request.PlaceOrderRequest;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.OrderResponse;
import vn.tqd.mobilemall.mallservice.order_service.dto.response.PlaceOrderResponse;
import vn.tqd.mobilemall.mallservice.order_service.entity.Cart;
import vn.tqd.mobilemall.mallservice.order_service.entity.CartItem;
import vn.tqd.mobilemall.mallservice.order_service.entity.Order;
import vn.tqd.mobilemall.mallservice.order_service.entity.OrderItem;

import vn.tqd.mobilemall.mallservice.order_service.entity.enums.OrderStatus;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.PaymentMethod;
import vn.tqd.mobilemall.mallservice.order_service.mapper.OrderMapper;
import vn.tqd.mobilemall.mallservice.order_service.repository.CartRepository;
import vn.tqd.mobilemall.mallservice.order_service.repository.OrderRepository;
import vn.tqd.mobilemall.mallservice.order_service.service.OrderService;
import vn.tqd.mobilemall.mallservice.payment_service.dto.request.PaymentProcessRequest;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentProcessResponse;
import vn.tqd.mobilemall.mallservice.payment_service.service.PaymentService;
import vn.tqd.mobilemall.mallservice.production_service.entity.ProductSku;
import vn.tqd.mobilemall.mallservice.production_service.repository.ProductSkuRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSaleItem;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;
import vn.tqd.mobilemall.mallservice.promotion_service.service.VoucherService;
import vn.tqd.mobilemall.mallservice.service.RedisService;
import vn.tqd.mobilemall.mallservice.utils.UserCurrent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductSkuRepository productSkuRepository;
    private final OrderMapper orderMapper;
    private final NotificationClient notificationClient;
    private final ShipmentClient shipmentClient;
    private final VoucherService voucherService;
    private final FlashSaleService flashSaleService;
    private final ShipmentClientSync shipmentClientSync;
    private final RedisService redisService;
    private final PaymentService paymentService;
    private final UpdateStockAsync updateStockAsync;
    @Value("${internal-apikey.secret}")
    private String shipmentApiKey;

    // --- FIX LỖI CIRCULAR REFERENCE TẠI ĐÂY ---
    // 1. Bỏ 'final' -> Lombok sẽ không đưa field này vào Constructor
    // 2. Thêm @Autowired -> Để Spring tự inject sau khi Bean đã được tạo
    // 3. Giữ @Lazy -> Để tạo Proxy, tránh lỗi vòng lặp
    @Autowired
    @Lazy
    private OrderService self;

    // Class nội bộ để lưu vết Flash Sale cần rollback
    @Data
    @AllArgsConstructor
    private static class FlashSaleRollbackInfo {
        String itemId;
        String userId;
        int quantity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // Rollback cho mọi lỗi Exception
    public PlaceOrderResponse placeOrder(PlaceOrderRequest request, UserCurrent userCurrent, HttpServletRequest httpRequest) {

        // Danh sách lưu vết để hoàn tác Redis nếu DB lỗi
        List<FlashSaleRollbackInfo> rollbackList = new ArrayList<>();
        List<UpdateStockProductSku> pendingDbStockUpdates = new ArrayList<>();
        boolean isVoucherAppliedToRedis = false;
        String appliedVoucherCode = request.getVoucherCode();
        try {
            // 1. Lấy giỏ hàng của user
            Cart cart = cartRepository.findByUserId(userCurrent.getUserID())
                    .orElseThrow(() -> new ResourceNotFoundException("Giỏ hàng trống"));

            // 2. Lọc các item được chọn
            List<CartItem> selectedItems = cart.getCartItems().stream()
                    .filter(CartItem::getIsSelected)
                    .collect(Collectors.toList());

            if (selectedItems.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 sản phẩm để thanh toán");
            }

            // 3. Khởi tạo biến
            BigDecimal originalTotal = BigDecimal.ZERO;
            BigDecimal finalTotal = BigDecimal.ZERO;
            List<OrderItem> orderItems = new ArrayList<>();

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

            // 4. Duyệt sản phẩm -> Trừ kho -> Tính tiền
            for (CartItem cartItem : selectedItems) {
                ProductSku sku = productSkuRepository.findById(cartItem.getSkuId())
                        .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại: " + cartItem.getSkuId()));

                // A. Tính giá gốc
                BigDecimal itemOriginalPrice = sku.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
                originalTotal = originalTotal.add(itemOriginalPrice);

                String appliedFlashSaleItemId = null;
                BigDecimal priceToUse = sku.getPrice();

                // B. XỬ LÝ FLASH SALE (REDIS)
                FlashSaleItem fsItem = flashSaleService.getActiveFlashSaleItem(sku.getId());

                if (fsItem != null) {
                    // Gọi Lua Script trừ kho Redis
                    int result = redisService.buyFlashSaleItemWithLua(
                            fsItem.getId(),
                            userCurrent.getUserID(),
                            cartItem.getQuantity()
                    );

                    if (result != 1) {
                        if (result == -1) throw new IllegalArgumentException("Hết hàng!");
                        if (result == -2) throw new IllegalArgumentException("Đã mua rồi!");

                        // --- BẮT LỖI DEBUG ---
                        if (result == -90) throw new RuntimeException("Lỗi Redis: Key bị Null");
                        if (result == -91) throw new RuntimeException("Lỗi Redis: User ID bị Null (Kiểm tra login)");
                        if (result == -92) throw new RuntimeException("Lỗi Redis: Số lượng (Quantity) lỗi format JSON");

                        // Lỗi khác
                        throw new RuntimeException("Lỗi hệ thống Flash Sale (Code: " + result + ")");
                    }

                    // --- QUAN TRỌNG: Ghi lại để lát nữa có lỗi thì hoàn tác ---
                    rollbackList.add(new FlashSaleRollbackInfo(fsItem.getId(), userCurrent.getUserID(), cartItem.getQuantity()));

                    priceToUse = fsItem.getSalePrice();
                    appliedFlashSaleItemId = fsItem.getId();

                    // Update "số lượng đã bán" vào DB
//                    flashSaleService.increaseSoldQuantity(fsItem.getId(), cartItem.getQuantity());
                }

                // C. TRỪ KHO VẬT LÝ (MySQL)
                if (sku.getStockQuantity() < cartItem.getQuantity()) {
                    throw new IllegalArgumentException("Sản phẩm " + sku.getProduct().getName() + " không đủ hàng");
                }
                UpdateStockProductSku updateStockProductSku = new UpdateStockProductSku();
                updateStockProductSku.setSkuId(sku.getId());
                updateStockProductSku.setStock(cartItem.getQuantity());
                pendingDbStockUpdates.add(updateStockProductSku);

                // D. Tính tổng
                BigDecimal subTotal = priceToUse.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
                finalTotal = finalTotal.add(subTotal);

                // Tạo OrderItem
                OrderItem orderItem = OrderItem.builder()
                        .order(order)
                        .skuId(sku.getId())
                        .productName(sku.getProduct().getName())
                        .skuInfo(sku.getSpecs())
                        .thumbnailUrl(sku.getImageUrl())
                        .price(priceToUse)
                        .quantity(cartItem.getQuantity())
                        .flashSaleItemId(appliedFlashSaleItemId)
                        .subTotal(subTotal)
                        .build();

                orderItems.add(orderItem);
            }

            // 5. Lưu Order LẦN 1 (để lấy ID)
            order.setOrderItems(orderItems);
            order.setOriginalAmount(originalTotal);
            order.setFinalAmount(finalTotal);
            order.setTotalAmount(finalTotal);

            Order savedOrder = orderRepository.save(order);

            // 6. XỬ LÝ VOUCHER (REDIS + DB)
            if (appliedVoucherCode != null && !appliedVoucherCode.isBlank()) {
                String userId = userCurrent.getUserID();

                // 🔴 XÓA ĐOẠN NÀY ĐI (VÌ TRONG VOUCHER SERVICE ĐÃ CÓ RỒI)
                /* int result = redisService.useVoucherWithLua(appliedVoucherCode, userId);
                if (result == -1) throw new IllegalArgumentException("Mã giảm giá đã hết lượt!");
                if (result == -2) throw new IllegalArgumentException("Bạn đã dùng mã này rồi!");
                */
                // 🔴 KẾT THÚC XÓA

                // B. Tính toán và lưu DB (Hàm này đã bao gồm việc trừ Redis)
                BigDecimal discount = voucherService.useVoucher(
                        appliedVoucherCode,
                        userId,
                        savedOrder.getId(),
                        finalTotal
                );

                // --- Đánh dấu đã trừ Redis thành công (Sau khi hàm trên chạy xong không lỗi) ---
                // Để nếu bên dưới có lỗi thì catch block biết đường mà hoàn tiền
                isVoucherAppliedToRedis = true;

                savedOrder.setVoucherCode(appliedVoucherCode);
                savedOrder.setDiscountAmount(discount);

                BigDecimal finalPriceAfterVoucher = finalTotal.subtract(discount).max(BigDecimal.ZERO);
                savedOrder.setFinalAmount(finalPriceAfterVoucher);
                savedOrder.setTotalAmount(finalPriceAfterVoucher);

                savedOrder = orderRepository.save(savedOrder);
            }

            // 7. Dọn giỏ hàng & Kết thúc
            cart.getCartItems().removeAll(selectedItems);
            cartRepository.save(cart);

            String paymentUrl = null;
            String message = "Đặt hàng thành công";

            // 8. LOGIC PHÂN CHIA THANH TOÁN
            if (savedOrder.getPaymentMethod() == PaymentMethod.COD) {
                // --- LOGIC CŨ CHO COD ---
                savedOrder.setStatus(OrderStatus.PENDING); // Hoặc logic của bạn
                orderRepository.save(savedOrder);

                // Tăng Best Seller
                for (OrderItem item : savedOrder.getOrderItems()) {
                    redisService.incrementSoldQuantity(item.getSkuId(), item.getQuantity());
                }

                // Gửi Noti & Shipment Async
                sendAsyncNotificationAndShipment(savedOrder, userCurrent);

            } else if (savedOrder.getPaymentMethod() == PaymentMethod.VNPAY) {
                // --- LOGIC MỚI: GỌI LUÔN VNPAY ---
                try {
                    // Tạo request cho PaymentService
                    PaymentProcessRequest payRequest = new PaymentProcessRequest();
                    payRequest.setOrderId(savedOrder.getId());
                    payRequest.setBankCode("NCB"); // Có thể lấy từ request gốc nếu có

                    // Gọi sang PaymentService
                    PaymentProcessResponse payResponse = paymentService.processPayment(payRequest, httpRequest);

                    paymentUrl = payResponse.getPaymentUrl();
                    message = "Vui lòng thực hiện thanh toán qua VNPAY";

                    // Lưu ý: Đơn VNPAY thì chưa tăng Best Seller, chưa gửi Ship vội
                    // Đợi Callback (IPN/Return) mới làm việc đó.

                } catch (Exception e) {
                    log.error("Lỗi tạo link thanh toán VNPAY: {}", e.getMessage());
                    // Nếu lỗi tạo link -> Vẫn trả về OrderID nhưng báo lỗi,
                    // FE có thể hiện nút "Thanh toán lại" sau.
                    message = "Đặt hàng thành công nhưng lỗi tạo link thanh toán. Vui lòng thử lại trong lịch sử đơn hàng.";
                }
            }
            for (UpdateStockProductSku request1 : pendingDbStockUpdates) {
                updateStockAsync.updateStockProductSku(request1);
            }
            // 9. TRẢ VỀ DTO
            return PlaceOrderResponse.builder()
                    .paymentUrl(paymentUrl)
                    .message(message)
                    .build();

        } catch (Exception e) {
            // =================================================================
            // CƠ CHẾ ROLLBACK THỦ CÔNG CHO REDIS (Manual Compensation)
            // =================================================================
            log.error("Lỗi đặt hàng: {}. Đang tiến hành hoàn tác Redis...", e.getMessage());

            // 1. Hoàn Flash Sale
            for (FlashSaleRollbackInfo info : rollbackList) {
                try {
                    redisService.revertFlashSaleItemWithLua(info.itemId, info.userId, info.quantity);
                    log.warn("Đã hoàn Redis FlashSale: Item {}, User {}", info.itemId, info.userId);
                } catch (Exception ex) {
                    log.error("CRITICAL: Lỗi hoàn FlashSale Redis: {}", ex.getMessage());
                }
            }

            // 2. Hoàn Voucher
            if (isVoucherAppliedToRedis && appliedVoucherCode != null) {
                try {
                    redisService.revertVoucherWithLua(appliedVoucherCode, userCurrent.getUserID());
                    log.warn("Đã hoàn Redis Voucher: {}", appliedVoucherCode);
                } catch (Exception ex) {
                    log.error("CRITICAL: Lỗi hoàn Voucher Redis: {}", ex.getMessage());
                }
            }
            // =================================================================

            throw e; // Ném tiếp lỗi để Spring Transaction rollback DB
        }
    }

    // Tách hàm gửi thông báo để code gọn hơn
    private void sendAsyncNotificationAndShipment(Order savedOrder, UserCurrent userCurrent) {
        try {
            NotificationRequest notiRequest = NotificationRequest.builder()
                    .userId(savedOrder.getUserId())
                    .email(userCurrent.getEmail())
                    .title("Đặt hàng thành công")
                    .content("Đơn hàng " + savedOrder.getOrderCode() + " đã tạo.")
                    .type("ORDER_SUCCESS")
                    .build();
            notificationClient.sendNotification(notiRequest);
        } catch (Exception e) {
            log.error("Lỗi gửi thông báo: {}", e.getMessage());
        }

        try {
            ShipmentRequest shipRequest = ShipmentRequest.builder()
                    .orderId(savedOrder.getId())
                    .userId(savedOrder.getUserId())
                    .codAmount(savedOrder.getFinalAmount())
                    .receiverInfo(savedOrder.getReceiverInfo())
                    .note(savedOrder.getNote())
                    .build();
            shipmentClient.createShipment(shipRequest);
        } catch (Exception e) {
            log.error("Lỗi tạo vận đơn: {}", e.getMessage());
        }
    }

    @Override
    public OrderResponse getOrderById(String orderId, UserCurrent userCurrent, List<String> roles) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại"));
        boolean isAdmin = roles.contains("ROLE_ADMIN");
        boolean isOwner = order.getUserId().equals(userCurrent.getUserID());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("Bạn không có quyền xem đơn hàng này");
        }
        return orderMapper.toOrderResponse(order);
    }

    @Override
    public Page<OrderResponse> getMyOrders(OrderStatus status,Pageable pageable, UserCurrent userCurrent) {
        return orderRepository.findByUserIdAndStatus(userCurrent.getUserID(),status, pageable)
                .map(orderMapper::toOrderResponse);
    }

    @Override
    public Page<OrderResponse> getAllOrders(OrderStatus status,String orderCode, Pageable pageable) {
        Page<Order> orderPage;
        if (status != null) {
            orderPage = orderRepository.findByStatus(status, pageable);
        }
        else if (orderCode != null) {
            orderPage = orderRepository.findByOrderCode(orderCode,pageable);
        }
    else {
            orderPage = orderRepository.findAll(pageable);
        }
        return orderPage.map(orderMapper::toOrderResponse);
    }

    @Override
    @Transactional
    public void cancelOrder(String orderId, String reason, UserCurrent userCurrent) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại"));

        if (!order.getUserId().equals(userCurrent.getUserID())) {
            throw new IllegalArgumentException("Bạn không có quyền hủy đơn hàng này");
        }

        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.PAID) {
            throw new IllegalArgumentException("Không thể hủy đơn hàng này!");
        }

        try {
            shipmentClientSync.cancelShipment(orderId,shipmentApiKey);
        } catch (FeignException e) {
            if (e.status() == 400) throw new ResourceNotFoundException("Shipper đang đi giao, không thể hủy!");
            if (e.status() != 404) throw e;
        }

        // Hoàn kho
        for (OrderItem item : order.getOrderItems()) {
            ProductSku sku = productSkuRepository.findById(item.getSkuId()).orElse(null);
            if (sku != null) {
                sku.setStockQuantity(sku.getStockQuantity() + item.getQuantity());
                productSkuRepository.save(sku);
            }
            if (item.getFlashSaleItemId() != null) {
                flashSaleService.restoreSoldQuantity(item.getFlashSaleItemId(), item.getQuantity());
                redisService.revertFlashSaleItemWithLua(item.getFlashSaleItemId(), order.getUserId(), item.getQuantity());
            }
        }

        // Hoàn Voucher
        if (order.getVoucherCode() != null) {
            try {
                voucherService.revertVoucher(order.getVoucherCode(), order.getUserId(), order.getId());
            } catch (Exception ignore) {}
            redisService.revertVoucherWithLua(order.getVoucherCode(), order.getUserId());
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setNote(order.getNote() + " | Lý do hủy: " + reason);
        orderRepository.save(order);

        // Gửi noti
        try {
            NotificationRequest notiRequest = NotificationRequest.builder()
                    .userId(order.getUserId())
                    .email(userCurrent.getEmail())
                    .title("Hủy đơn hàng thành công!")
                    .content("Đơn hàng " + order.getOrderCode() + " đã được hủy.")
                    .type("ORDER_SUCCESS")
                    .build();
            notificationClient.sendNotification(notiRequest);
        } catch (Exception e) {
            log.error("Lỗi gửi thông báo: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SỬA LỖI TRANSACTION KHI QUÉT ĐƠN HẾT HẠN
    // =========================================================================

    @Override
    public void scanAndCancelTimeoutOrders() {
        log.info("---- SERVICE: Bắt đầu quét đơn hàng hết hạn thanh toán ----");
        LocalDateTime timeoutThreshold = LocalDateTime.now().minusMinutes(5);
        List<Order> pendingOrders = orderRepository.findByStatusAndCreatedAtBefore(OrderStatus.PENDING, timeoutThreshold);

        if (pendingOrders.isEmpty()) return;

        for (Order order : pendingOrders) {
            if(PaymentMethod.VNPAY.name().equals(order.getPaymentMethod())) {
                try {
                    // QUAN TRỌNG: Gọi qua 'self' (Bean Proxy) để @Transactional có tác dụng
                    self.cancelTimeoutOrderInternal(order);
                } catch (Exception e) {
                    log.error("Lỗi xử lý đơn timeout {}: {}", order.getId(), e.getMessage());
                }
            }
        }
    }

    // Hàm này cần Transaction riêng biệt cho từng đơn (REQUIRES_NEW để an toàn nhất)
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void cancelTimeoutOrderInternal(Order order) {
        log.info("Đang hủy đơn hàng treo: {}", order.getId());

        order.setStatus(OrderStatus.CANCELLED);
        order.setNote("Hết hạn thanh toán (System Auto Cancel)");
        orderRepository.save(order);

        // Hoàn kho Redis FlashSale
        if (order.getOrderItems() != null) {
            for (OrderItem item : order.getOrderItems()) {
                if (item.getFlashSaleItemId() != null) {
                    redisService.revertFlashSaleItemWithLua(
                            item.getFlashSaleItemId(),
                            order.getUserId(),
                            item.getQuantity()
                    );
                }
            }
        }

        // Hoàn kho Redis Voucher
        if (order.getVoucherCode() != null) {
            redisService.revertVoucherWithLua(order.getVoucherCode(), order.getUserId());
        }
    }

    private String generateOrderCode() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String millisPart = String.valueOf(System.currentTimeMillis() % 100000);
        String randomPart = UUID.randomUUID().toString().substring(0,3).toUpperCase();
        return "ORD-" + datePart + "-" + millisPart + randomPart;
    }

}
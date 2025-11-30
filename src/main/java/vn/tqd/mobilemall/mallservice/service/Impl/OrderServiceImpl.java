package vn.tqd.mobilemall.mallservice.service.Impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.tqd.mobilemall.mallservice.client.payload.request.SendNotificationRequest;
import vn.tqd.mobilemall.mallservice.dto.OrderCreatedEvent;
import vn.tqd.mobilemall.mallservice.dto.request.OrderRequest;
import vn.tqd.mobilemall.mallservice.dto.response.OrderResponse;
import vn.tqd.mobilemall.mallservice.entity.Order;
import vn.tqd.mobilemall.mallservice.entity.OrderItem;
import vn.tqd.mobilemall.mallservice.mapper.OrderMapper;
import vn.tqd.mobilemall.mallservice.repository.OrderRepository;
import vn.tqd.mobilemall.mallservice.repository.ProductRepository;
import vn.tqd.mobilemall.mallservice.service.OrderService;
import vn.tqd.mobilemall.mallservice.utils.SecurityUtils;

import java.math.BigDecimal;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final OrderMapper orderMapper;
    private final RabbitTemplate rabbitTemplate; // Dùng để bắn tin nhắn
    @Value("${queue.notification-mall.routing-key}")
    private String routingKey;

    @Value("${queue.notification-mall.queue}")
    private String queueName;

    @Value("${queue.notification-mall.exchange}")
    private String exchangeName;
    @Value("${queue.mall-shipments.routing-key}")
    private String routingKey1;

    @Value("${queue.mall-shipments.queue}")
    private String queueName1;

    @Value("${queue.mall-shipments.exchange}")
    private String exchangeName1;
    @Override
    @Transactional(rollbackFor = Exception.class) // Gặp lỗi là rollback sạch
    public OrderResponse placeOrder(OrderRequest request) {
        // 1. MapStruct chuyển đổi DTO -> Entity
        Order order = orderMapper.toEntity(request);

        // 2. Tính tổng tiền & Trừ kho
        // Thay vì BigDecimal.ZERO, giờ dùng số 0 bình thường
        Integer totalAmount = 0; // <--- Thay đổi 1: Khởi tạo bằng 0

        for (OrderItem item : order.getItems()) {

            item.setOrder(order);
            // --- TÍNH TOÁN (Đơn giản hơn nhiều) ---
            // Giả sử item.getProductPrice() và item.getQuantity() đều đã là Integer
            Integer lineTotal = item.getProductPrice() * item.getQuantity(); // <--- Thay đổi 2: Dùng dấu nhân (*)

            // Cộng dồn vào tổng
            totalAmount += lineTotal; // <--- Thay đổi 3: Dùng dấu cộng (+=)

            // --- TRỪ KHO ---
            int updatedRows = productRepository.decreaseStock(item.getProductId(), item.getQuantity());
            if (updatedRows == 0) {
                throw new RuntimeException("Sản phẩm " + item.getProductName() + " đã hết hàng!");
            }
        }

        // Set tổng tiền vào đơn hàng
        order.setTotalAmount(totalAmount);
        order.setUserId(SecurityUtils.getCurrentUserId());

        // 3. Lưu đơn hàng
        Order savedOrder = orderRepository.save(order);

        SendNotificationRequest sendNotificationRequest = new SendNotificationRequest();
        sendNotificationRequest.setOrderId(savedOrder.getId());
        sendNotificationRequest.setUserId(savedOrder.getUserId());
        sendNotificationRequest.setAmount(savedOrder.getTotalAmount().doubleValue());
        sendNotificationRequest.setMessage("Bạn vừa đặt đơn hàng mới thành công!");
//    notificationClient.sendNotification(sendNotificationRequest);
//        //Fire and forget
        rabbitTemplate.convertAndSend(exchangeName, routingKey, sendNotificationRequest);

        log.info("(createOrder)Send notification request: {}", request);

        OrderCreatedEvent orderCreatedEvent = new OrderCreatedEvent();
        orderCreatedEvent.setOrderId(savedOrder.getId());
        orderCreatedEvent.setOrderSn(savedOrder.getOrderSn());
        orderCreatedEvent.setReceiverName(savedOrder.getReceiverName());
        orderCreatedEvent.setReceiverPhone(savedOrder.getReceiverPhone());
        orderCreatedEvent.setReceiverAddress(savedOrder.getReceiverAddress());
        orderCreatedEvent.setNote(savedOrder.getNote());
        orderCreatedEvent.setProductNames(savedOrder.getItems().stream().map(OrderItem::getProductName).toList());
        rabbitTemplate.convertAndSend(exchangeName1, routingKey1, orderCreatedEvent);
        log.info("(createShipment)Send notification request: {}", orderCreatedEvent);

        // 5. Trả về kết quả cho Frontend
        return orderMapper.toResponse(savedOrder);
    }
}

package vn.tqd.mobilemall.mallservice.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.order_service.dto.ShipmentStatusEvent;
import vn.tqd.mobilemall.mallservice.order_service.entity.Order;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.OrderStatus;
import vn.tqd.mobilemall.mallservice.order_service.repository.OrderRepository;

@Component
@RequiredArgsConstructor
@Slf4j
public class ShipmentStatusListener {

    private final OrderRepository orderRepository;

    @RabbitListener(queues = "${queue.mall-shipments.queue[1]}")
    public void handleShipmentUpdate(ShipmentStatusEvent event) {
        log.info("Nhận cập nhật từ Shipment: Order {} -> Status {}", event.getOrderId(), event.getNewStatus());

        // Tìm đơn hàng
        Order order = orderRepository.findById(event.getOrderId()).orElse(null);
        if (order == null) return;

        // Logic ánh xạ trạng thái (Mapping)
        switch (event.getNewStatus()) {
            case "DELIVERED":
                order.setStatus(OrderStatus.COMPLETED); // Đơn hàng thành công
                // TODO: Cộng điểm tích lũy cho User ở đây
                break;

            case "CANCELLED":
            case "RETURNED":
                order.setStatus(OrderStatus.CANCELLED);
                // TODO: Hoàn tiền vào ví nếu đã thanh toán trước
                break;

            case "DELIVERING":
                // Có thể thêm trạng thái DELIVERING cho Order nếu muốn
                break;
        }

        orderRepository.save(order);
    }
}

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
        log.info("Nhận sự kiện từ Shipment Service: OrderID={} -> NewStatus={}", event.getOrderId(), event.getNewStatus());

        // 1. Tìm đơn hàng
        Order order = orderRepository.findById(event.getOrderId()).orElse(null);
        if (order == null) {
            log.warn("Không tìm thấy Order với ID: {}", event.getOrderId());
            return;
        }

        OrderStatus currentStatus = order.getStatus();
        boolean isUpdated = false;

        // 2. Logic ánh xạ từ ShipmentStatus sang OrderStatus
        // Lưu ý: event.getNewStatus() là String trùng tên với Enum ShipmentStatus
        switch (event.getNewStatus()) {

            // --- GIAI ĐOẠN 1: BẮT ĐẦU GIAO HÀNG ---
            case "READY_TO_PICK":
                // Thường thì lúc này Order vẫn là PAID (Đã thanh toán/Chờ xử lý).
                // Chưa cần cập nhật gì, hoặc có thể log lại.
                break;

            case "PICKED_UP":  // Shipper đã đến lấy hàng
            case "DELIVERING": // Đang trên đường đi
                // Chỉ chuyển sang SHIPPING nếu đơn đang ở trạng thái chờ (PENDING hoặc PAID)
                // PENDING: Trường hợp COD (chưa thanh toán nhưng shop vẫn gửi)
                // PAID: Trường hợp đã thanh toán VNPay
                if (currentStatus == OrderStatus.PAID || currentStatus == OrderStatus.PENDING) {
                    order.setStatus(OrderStatus.SHIPPING);
                    isUpdated = true;
                }
                break;

            // --- GIAI ĐOẠN 2: GIAO THÀNH CÔNG ---
            case "DELIVERED":
                // Chỉ update nếu đơn chưa hoàn thành
                if (currentStatus != OrderStatus.COMPLETED && currentStatus != OrderStatus.REFUNDED) {
                    order.setStatus(OrderStatus.COMPLETED);
                    isUpdated = true;

                    log.info("Đơn hàng {} giao thành công. Kích hoạt cộng điểm thưởng...", order.getId());
                    // TODO: Gọi Loyalty Service cộng điểm (nếu có)
                }
                break;

            // --- GIAI ĐOẠN 3: THẤT BẠI / HỦY ---
            case "RETURNED":  // Khách không nhận, hoàn về shop
            case "CANCELLED": // Vận đơn bị hủy (do mất hàng, vỡ hàng...)
                // Chỉ update nếu đơn chưa bị hủy trước đó
                if (currentStatus != OrderStatus.CANCELLED && currentStatus != OrderStatus.REFUNDED) {
                    order.setStatus(OrderStatus.CANCELLED);
                    isUpdated = true;

                    log.warn("Đơn hàng {} bị Hủy/Hoàn trả từ phía vận chuyển.", order.getId());
                    // TODO: Nếu đơn là PAID (đã trả tiền trước), cần bắn sự kiện để Hoàn tiền (Refund)
                }
                break;

            default:
                log.debug("Trạng thái Shipment '{}' không ảnh hưởng OrderStatus.", event.getNewStatus());
                break;
        }

        // 3. Lưu vào DB nếu có thay đổi
        if (isUpdated) {
            orderRepository.save(order);
            // TODO: Gửi thông báo (Notification) cho User: "Đơn hàng của bạn đang được giao..."
        }
    }
}
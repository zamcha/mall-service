package vn.tqd.mobilemall.mallservice.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.client.payload.ShipmentRequest;


@Component
@RequiredArgsConstructor
@Slf4j
public class ShipmentClient {

    private final RabbitTemplate rabbitTemplate;
    @Value("${queue.mall-shipments.exchange}")
    private String exchangeName;
    @Value("${queue.mall-shipments.routing-key[0]}")
    private String routingKey;


    public void createShipment(ShipmentRequest request) {
        try {
            log.info("Gửi yêu cầu tạo vận đơn cho đơn hàng: {}", request.getOrderId());
            rabbitTemplate.convertAndSend(
                    exchangeName,
                    routingKey,
                    request
            );
        } catch (Exception e) {
            log.error("Lỗi gửi RabbitMQ Shipment: ", e);
        }
    }

}
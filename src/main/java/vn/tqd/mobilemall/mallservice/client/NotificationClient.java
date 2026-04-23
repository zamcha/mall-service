package vn.tqd.mobilemall.mallservice.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.client.payload.NotificationRequest;
import vn.tqd.mobilemall.mallservice.config.RabbitMQConfig;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationClient {

    @Value("${queue.notification-mall.exchange}")
    private String exchangeName;
    @Value("${queue.notification-mall.routing-key}")
    private String routingKey;
    private final RabbitTemplate rabbitTemplate;

    public void sendNotification(NotificationRequest request) {
        try {
            log.info("Đang gửi thông báo đến RabbitMQ cho user: {}", request.getEmail());

            // Gửi tin nhắn vào Exchange với Routing Key cụ thể
            rabbitTemplate.convertAndSend(
                    exchangeName,
                    routingKey,
                    request
            );

            log.info("Đã gửi thành công!");
        } catch (Exception e) {
            log.error("Lỗi khi gửi RabbitMQ: ", e);
            // Có thể throw exception hoặc lưu log để retry sau
        }
    }
}
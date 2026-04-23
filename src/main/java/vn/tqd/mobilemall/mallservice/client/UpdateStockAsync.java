package vn.tqd.mobilemall.mallservice.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.client.payload.ShipmentRequest;
import vn.tqd.mobilemall.mallservice.client.payload.UpdateStockProductSku;

@Component
@RequiredArgsConstructor
@Slf4j
public class UpdateStockAsync {
    private final RabbitTemplate rabbitTemplate;
    @Value("${queue.mall-update-stock-productSku.exchange}")
    private String exchangeName;
    @Value("${queue.mall-update-stock-productSku.routing-key}")
    private String routingKey;
    public void updateStockProductSku(UpdateStockProductSku request) {
        try {
            log.info("Cập nhật số lượng hàng còn lại của sản phẩm : {}", request.getSkuId());
            rabbitTemplate.convertAndSend(
                    exchangeName,
                    routingKey,
                    request
            );
        } catch (Exception e) {
            log.error("Lỗi gửi RabbitMQ Mall: ", e);
        }
    }
}

package vn.tqd.mobilemall.mallservice.listener;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.client.payload.UpdateStockProductSku;
import vn.tqd.mobilemall.mallservice.production_service.repository.ProductSkuRepository;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductSkuStockListener {
    private final ProductSkuRepository productSkuRepository;

    @RabbitListener(queues = "${queue.mall-update-stock-productSku.queue}")
    @Transactional
    public void handleProductSkuStockUpdate(UpdateStockProductSku response) {
        log.info("Nhận sự kiện từ Mall Service: skuId={}->updateStock={}",response.getSkuId(),response.getStock());
        productSkuRepository.decreaseStock(response.getSkuId(), response.getStock());
        log.info("Cập nhật số lượng tồn kho của sản phẩm thành công");
    }
}

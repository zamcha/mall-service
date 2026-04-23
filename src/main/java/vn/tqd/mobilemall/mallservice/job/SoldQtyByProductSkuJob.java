package vn.tqd.mobilemall.mallservice.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductService;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;

@Component
@RequiredArgsConstructor
@Slf4j
public class SoldQtyByProductSkuJob {
    private final ProductService productService;
    @Scheduled(fixedDelay = 3600000)
    public void runRecovery() {
        try {
            log.info("---- JOB [Recovery DB->Redis]: Bắt đầu kiểm tra và khôi phục cache ----");

            productService.restoreSoldQuantitiesIfMissing();

            log.info("---- JOB [Recovery DB->Redis]: Hoàn tất ----");
        } catch (Exception e) {
            log.error("---- JOB [Recovery DB->Redis]: Lỗi khôi phục: {}", e.getMessage());
        }
    }
}

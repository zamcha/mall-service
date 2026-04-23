package vn.tqd.mobilemall.mallservice.promotion_service.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;

@Component
@RequiredArgsConstructor
@Slf4j
public class FlashSaleCacheWarmer implements ApplicationRunner {

    private final FlashSaleService flashSaleService;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try {
            log.info("STARTUP: Đang khởi tạo Cache Flash Sale...");
            // Gọi hàm kiểm tra và nạp cache
            flashSaleService.restoreMissingCache();
            log.info("Khởi tạo Cache Flash Sale thành công");
        }catch (Exception e) {
            log.error("Khởi tạo Cache Flash Sale thất bại");
        }
    }
}
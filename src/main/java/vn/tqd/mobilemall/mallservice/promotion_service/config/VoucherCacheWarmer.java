package vn.tqd.mobilemall.mallservice.promotion_service.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;
import vn.tqd.mobilemall.mallservice.promotion_service.service.VoucherService;

@Component
@RequiredArgsConstructor
@Slf4j
public class VoucherCacheWarmer implements ApplicationRunner {

    private final VoucherService voucherService;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try {
            log.info("STARTUP: Đang khởi tạo Cache Voucher...");
            // Gọi hàm kiểm tra và nạp cache
            voucherService.restoreMissingCache();
            log.info("Khởi tạo Cache Voucher thành công");
        }catch (Exception e) {
            log.error("Khởi tạo Cache Voucher thất bại");
        }
    }
}
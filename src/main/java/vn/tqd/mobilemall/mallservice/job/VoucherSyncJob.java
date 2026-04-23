package vn.tqd.mobilemall.mallservice.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.promotion_service.service.VoucherService;

@Component
@RequiredArgsConstructor
@Slf4j
public class VoucherSyncJob {

    // Inject Service thay vì Repository
    private final VoucherService voucherService;

    // Chạy mỗi 5 phút (60000ms)
    @Scheduled(fixedDelay = 300000)
    public void syncVoucherUsageToMySQL() {
        try {
            log.info("---- JOB: Bắt đầu đồng bộ Voucher  từ Redis xuống DB----");

            voucherService.syncVoucherUsageFromRedisToDb();

            log.info("---- JOB: Kết thúc đồng bộ Voucher từ Redis xuống DB ----");
        }catch (Exception e) {
            log.error("---- JOB: Lỗi đồng bộ Voucher từ Redis xuống DB ----");
        }
    }
    @Scheduled(fixedDelay = 3600000)
    public void runRecovery() {
        try {
            log.info("---- JOB: Bắt đầu đồng bộ data Voucher từ DB lên Redis ----");
            // Chỉ nạp lại những key bị mất (Missing keys)
            // Không ghi đè dữ liệu đang chạy
            voucherService.restoreMissingCache();
            log.info("---- JOB: Kết thúc đồng bộ data Voucher từ DB lên Redis----");
        }catch (Exception e) {
            log.error("---- JOB: Lỗi đồng bộ data Voucher từ DB lên Redis----");
        }
    }
}
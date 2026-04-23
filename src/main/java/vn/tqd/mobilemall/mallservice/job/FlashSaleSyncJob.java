package vn.tqd.mobilemall.mallservice.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;

@Component
@RequiredArgsConstructor
@Slf4j
public class FlashSaleSyncJob {

    private final FlashSaleService flashSaleService;

    /**
     * JOB 1: ĐỒNG BỘ SỐ LIỆU TỪ REDIS VỀ MYSQL
     * Mục đích: Cập nhật số lượng đã bán vào DB để Admin xem báo cáo.
     * Tần suất: 5 phút/lần (300.000 ms)
     */
    @Scheduled(fixedDelay = 300000)
    public void syncFlashSaleStockToMySQL() {
        try {
            log.info("---- JOB [Sync Redis->DB]: Bắt đầu đồng bộ tồn kho Flash Sale ----");

            flashSaleService.syncStockFromRedisToDb();

            log.info("---- JOB [Sync Redis->DB]: Hoàn tất ----");
        } catch (Exception e) {
            // Log error nhưng không throw để tránh Job bị dừng vĩnh viễn
            log.error("---- JOB [Sync Redis->DB]: Lỗi đồng bộ: {}", e.getMessage());
        }
    }

    /**
     * JOB 2: CƠ CHẾ TỰ PHỤC HỒI (SELF-HEALING)
     * Mục đích: Kiểm tra xem có key Redis nào bị mất không (do TTL, Eviction, Crash).
     * Logic: Chỉ nạp lại những key KHÔNG TỒN TẠI. Không ghi đè key đang có.
     * Tần suất: 1 tiếng/lần (3.600.000 ms)
     */
    @Scheduled(fixedDelay = 3600000)
    public void runRecovery() {
        try {
            log.info("---- JOB [Recovery DB->Redis]: Bắt đầu kiểm tra và khôi phục cache ----");

            flashSaleService.restoreMissingCache();

            log.info("---- JOB [Recovery DB->Redis]: Hoàn tất ----");
        } catch (Exception e) {
            log.error("---- JOB [Recovery DB->Redis]: Lỗi khôi phục: {}", e.getMessage());
        }
    }
}
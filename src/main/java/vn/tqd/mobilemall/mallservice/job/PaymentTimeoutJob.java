package vn.tqd.mobilemall.mallservice.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.tqd.mobilemall.mallservice.order_service.service.OrderService;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentTimeoutJob {

    private final OrderService orderService;

    // Chạy mỗi 15 phút (300.000ms)
    @Scheduled(fixedDelay = 900000)
    public void scanTimeoutOrders() {
        // Gọi Service thực thi
        orderService.scanAndCancelTimeoutOrders();
    }
}
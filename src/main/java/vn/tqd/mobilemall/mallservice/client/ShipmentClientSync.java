package vn.tqd.mobilemall.mallservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "shipment-service", path = "/api/v1/shipments")
public interface ShipmentClientSync {

    // Gọi vào endpoint internal
    // Dùng @RequestHeader để gửi secret key
    @PostMapping("/internal/order/{orderId}/cancel")
    void cancelShipment(
            @PathVariable("orderId") String orderId,
            @RequestHeader("X-Internal-Api-Key") String apiKey
    );
}
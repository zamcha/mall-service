package vn.tqd.mobilemall.mallservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "shipment-service", path = "/api/v1/shipments")
public interface ShipmentClientSync {


    // --- THÊM HÀM NÀY ---
    @PostMapping("/order/{orderId}/cancel")
    void cancelShipment(@PathVariable("orderId") String orderId);
}

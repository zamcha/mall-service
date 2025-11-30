package vn.tqd.mobilemall.mallservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import vn.tqd.mobilemall.mallservice.client.payload.request.SendNotificationRequest;
import vn.tqd.mobilemall.mallservice.dto.OrderCreatedEvent;

@FeignClient(name = "shipment-service")
public interface MallShipmentClient {
    @PostMapping(value="/api/v1/shipments")
    ResponseEntity<Void> sendNotification(@RequestBody OrderCreatedEvent request);
}

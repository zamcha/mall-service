package vn.tqd.mobilemall.mallservice.order_service.dto;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

@Data
@Builder
public class ShipmentStatusEvent implements Serializable {
    private String orderId;
    private String newStatus;
}

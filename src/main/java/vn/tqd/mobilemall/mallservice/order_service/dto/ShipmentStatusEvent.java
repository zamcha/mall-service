package vn.tqd.mobilemall.mallservice.order_service.dto;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

@Data
@Builder
public class ShipmentStatusEvent implements Serializable {
    private static final long serialVersionUID = 1L;
    private String orderId;
    private String newStatus;
}

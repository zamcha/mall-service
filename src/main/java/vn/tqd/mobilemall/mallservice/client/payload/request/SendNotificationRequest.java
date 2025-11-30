package vn.tqd.mobilemall.mallservice.client.payload.request;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class SendNotificationRequest {
    private Integer orderId;
    private Integer userId;
    private Double amount;
    private String message;

}

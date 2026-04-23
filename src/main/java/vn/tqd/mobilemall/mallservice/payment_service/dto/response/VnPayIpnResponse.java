// File: .../dto/response/VnPayIpnResponse.java
package vn.tqd.mobilemall.mallservice.payment_service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VnPayIpnResponse implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private String RspCode;
    private String Message;
}
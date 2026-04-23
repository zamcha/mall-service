package vn.tqd.mobilemall.mallservice.payment_service.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundRequest implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    @NotNull(message = "Mã đơn hàng không được để trống")
    private String orderId;

    @NotNull(message = "Số tiền hoàn không được để trống")
    private BigDecimal amount; // Số tiền muốn hoàn (Có thể hoàn một phần hoặc toàn bộ)

    private String transactionDate; // Ngày giao dịch gốc (VNPay yêu cầu format: yyyyMMddHHmmss) để tìm giao dịch

    private String reason; // Lý do hoàn tiền (VD: Khách hủy đơn, Hết hàng...)

    private String createdBy; // Tên người thực hiện (Admin hoặc System)
}
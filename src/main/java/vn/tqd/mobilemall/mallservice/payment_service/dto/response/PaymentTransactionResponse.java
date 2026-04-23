package vn.tqd.mobilemall.mallservice.payment_service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentTransactionResponse implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private String id;              // ID giao dịch trong DB
    private String orderId;         // Mã đơn hàng
    private BigDecimal amount;      // Số tiền
    private String paymentMethod;   // VNPAY, COD...
    private String status;          // SUCCESS, FAILED, PENDING

    // Các trường chi tiết từ VNPAY
    private String referenceNumber; // Mã tham chiếu (vnp_TxnRef)
    private String transactionNo;   // Mã giao dịch phía VNPAY (vnp_TransactionNo)
    private String bankCode;        // Ngân hàng (NCB, VCB...)
    private String cardType;        // Loại thẻ (ATM, VISA...)

    private String message;         // Thông báo lỗi hoặc thành công
    private LocalDateTime createdAt; // Thời gian giao dịch
}
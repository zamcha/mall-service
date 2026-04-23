package vn.tqd.mobilemall.mallservice.promotion_service.service;

import jakarta.validation.constraints.NotBlank;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.CreateVoucherRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.VoucherResponse;

import java.math.BigDecimal;
import java.util.List;

public interface VoucherService {
    VoucherResponse createVoucher(CreateVoucherRequest request);

    List<VoucherResponse> getAllActiveVouchers();

    // Hàm này quan trọng: Tính tiền giảm giá
    BigDecimal calculateDiscount(String code, BigDecimal orderTotal);

    // Hàm trừ số lượng (Gọi khi đặt hàng thành công)
    BigDecimal useVoucher(String code, String userId, String orderId,BigDecimal orderTotal);
    void revertVoucher(String code, String userId, String orderId);

    List<VoucherResponse> getAllVouchers();

    void deleteVoucherById(@NotBlank String id);
    VoucherResponse getVoucherByCode(String code);
    Integer getRemainingQuantity(String code);
    void syncVoucherUsageFromRedisToDb();
    void restoreMissingCache();
    void adminReloadVoucherCache();
}
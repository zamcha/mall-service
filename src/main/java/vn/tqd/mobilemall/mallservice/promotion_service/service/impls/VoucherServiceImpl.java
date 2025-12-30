package vn.tqd.mobilemall.mallservice.promotion_service.service.impls;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.order_service.service.OrderService;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.CreateVoucherRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.VoucherResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.Voucher;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.VoucherUsage;
import vn.tqd.mobilemall.mallservice.promotion_service.mapper.VoucherMapper;
import vn.tqd.mobilemall.mallservice.promotion_service.repository.VoucherRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.repository.VoucherUsageRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.service.VoucherService;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.enums.DiscountType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VoucherServiceImpl implements VoucherService {

    private final VoucherRepository voucherRepository;
    private final VoucherUsageRepository voucherUsageRepository;
    private final VoucherMapper voucherMapper;

    @Override
    @Transactional
    public VoucherResponse createVoucher(CreateVoucherRequest request) {
        if (voucherRepository.existsByCode(request.getCode())) {
            throw new IllegalArgumentException("Mã voucher đã tồn tại");
        }
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("Ngày kết thúc phải sau ngày bắt đầu");
        }

        Voucher voucher = voucherMapper.toEntity(request);
        return voucherMapper.toResponse(voucherRepository.save(voucher));
    }

    @Override
    public List<VoucherResponse> getAllActiveVouchers() {
        LocalDateTime now = LocalDateTime.now();
        return voucherMapper.toResponseList(
                voucherRepository.findByIsActiveTrueAndStartDateBeforeAndEndDateAfter(now, now)
        );
    }

    @Override
    public BigDecimal calculateDiscount(String code, BigDecimal orderTotal) {
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Mã voucher không tồn tại"));

        validateVoucher(voucher, orderTotal);

        return computeDiscountAmount(voucher, orderTotal);
    }

    @Override
    @Transactional
    public BigDecimal useVoucher(String code, String userId, String orderId, BigDecimal orderTotal) {
        // 1. Lấy thông tin Voucher (Có khóa dòng để tránh tranh chấp nếu cần thiết - PESSIMISTIC_WRITE)
        // Ở đây dùng findByCode thường, nhưng thực tế nên dùng SELECT ... FOR UPDATE nếu traffic cực cao
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher không tìm thấy"));

        // 2. Validate các điều kiện cơ bản
        validateVoucher(voucher, orderTotal);

        // 3. Kiểm tra giới hạn số lần dùng của User (Logic bổ sung)
        long userUsageCount = voucherUsageRepository.countByVoucherIdAndUserId(voucher.getVoucherId(), userId);
        if (userUsageCount >= voucher.getLimitPerUser()) {
            throw new IllegalArgumentException("Bạn đã hết lượt sử dụng voucher này (" + voucher.getLimitPerUser() + " lần)");
        }

        // Tính toán số tiền được giảm
        BigDecimal discountAmount = computeDiscountAmount(voucher, orderTotal);

        // Update số lượng đã dùng
        voucher.setUsageCount(voucher.getUsageCount() + 1);
        voucherRepository.save(voucher);

        // Lưu lịch sử
        VoucherUsage usage = VoucherUsage.builder()
                .voucherId(voucher.getVoucherId())
                .userId(userId)
                .orderId(orderId)
                .discountAmount(discountAmount)
                .usedAt(LocalDateTime.now())
                .build();
        voucherUsageRepository.save(usage);

        // 2. TRẢ VỀ SỐ TIỀN GIẢM CHO NƠI GỌI (ORDER SERVICE)
        return discountAmount;
    }

    @Override
    @Transactional
    public void revertVoucher(String code, String userId, String orderId) {
        // 1. Tìm Voucher
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher không tồn tại"));

        // 2. Tìm lịch sử dùng (để xóa hoặc đánh dấu đã hoàn)
        VoucherUsage usage = voucherUsageRepository.findByVoucherIdAndOrderId(voucher.getVoucherId(), orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch sử dùng voucher cho đơn này"));

        // 3. Hoàn lại lượt dùng cho Voucher gốc
        voucher.setUsageCount(voucher.getUsageCount() - 1);
        voucherRepository.save(voucher);

        // 4. Xóa lịch sử dùng (Để khách có thể dùng lại mã này cho đơn khác)
        voucherUsageRepository.delete(usage);
    }

    @Override
    public List<VoucherResponse> getAllVouchers() {
        List<Voucher> vouchers = voucherRepository.findAll();
        return voucherMapper.toResponseList(
               vouchers);
    }

    @Override
    @Transactional
    public void deleteVoucherById(String id) {
        Voucher voucher = voucherRepository.findById(id)
                .orElseThrow(()-> new ResourceNotFoundException("không tìm thấy voucher"));
        voucher.setIsActive(false);
        voucherRepository.save(voucher);
    }

    // --- HELPER METHODS ---

    /**
     * Hàm nội bộ: Chỉ chịu trách nhiệm tính toán con số, không truy vấn DB
     */
    private BigDecimal computeDiscountAmount(Voucher voucher, BigDecimal orderTotal) {
        BigDecimal discountAmount;

        if (voucher.getDiscountType() == DiscountType.FIXED_AMOUNT) {
            discountAmount = voucher.getDiscountValue();
        } else {
            // Tính %: orderTotal * value / 100
            discountAmount = orderTotal.multiply(voucher.getDiscountValue())
                    .divide(BigDecimal.valueOf(100));

            // Check giảm tối đa (Max Discount) cho loại phần trăm
            if (voucher.getMaxDiscountAmount() != null
                    && discountAmount.compareTo(voucher.getMaxDiscountAmount()) > 0) {
                discountAmount = voucher.getMaxDiscountAmount();
            }
        }

        // Không được giảm quá giá trị đơn hàng (Tránh âm tiền)
        if (discountAmount.compareTo(orderTotal) > 0) {
            return orderTotal;
        }

        return discountAmount;
    }

    private void validateVoucher(Voucher voucher, BigDecimal orderTotal) {
        LocalDateTime now = LocalDateTime.now();
        if (!voucher.getIsActive()) {
            throw new IllegalArgumentException("Voucher đang bị khóa");
        }
        if (now.isBefore(voucher.getStartDate())) {
            throw new IllegalArgumentException("Voucher chưa đến đợt dùng");
        }
        if (now.isAfter(voucher.getEndDate())) {
            throw new IllegalArgumentException("Voucher đã hết hạn");
        }
        if (voucher.getUsageCount() >= voucher.getUsageLimit()) {
            throw new IllegalArgumentException("Voucher đã hết số lượng phát hành");
        }
        if (orderTotal.compareTo(voucher.getMinOrderValue()) < 0) {
            throw new IllegalArgumentException("Đơn hàng chưa đạt giá trị tối thiểu: " + voucher.getMinOrderValue());
        }
    }
}
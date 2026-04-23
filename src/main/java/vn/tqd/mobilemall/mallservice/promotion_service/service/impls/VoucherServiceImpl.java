package vn.tqd.mobilemall.mallservice.promotion_service.service.impls;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.order_service.repository.OrderRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.CreateVoucherRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.VoucherResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.Voucher;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.VoucherUsage;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.enums.DiscountType;
import vn.tqd.mobilemall.mallservice.promotion_service.mapper.VoucherMapper;
import vn.tqd.mobilemall.mallservice.promotion_service.repository.VoucherRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.repository.VoucherUsageRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.service.VoucherService;
import vn.tqd.mobilemall.mallservice.service.RedisService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoucherServiceImpl implements VoucherService {

    private final VoucherRepository voucherRepository;
    private final OrderRepository orderRepository;
    private final VoucherUsageRepository voucherUsageRepository;
    private final VoucherMapper voucherMapper;
    private final RedisService redisService;
    private final RedisTemplate<String, Object> redisTemplate;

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
        Voucher savedVoucher = voucherRepository.save(voucher);

        // Map sang Response để lưu cache
        VoucherResponse response = voucherMapper.toResponse(savedVoucher);

        // A. Nạp Số lượng (cho Lua Script)
        redisService.setVoucherStock(savedVoucher.getCode(), savedVoucher.getUsageLimit());

        // B. Nạp Thông tin (cho App hiển thị) <--- THÊM DÒNG NÀY
        redisService.setVoucherInfo(savedVoucher.getCode(), response);

        return response;
    }

    // --- SỬA LẠI HÀM NÀY ĐỂ DÙNG REDIS ---
    @Override
    @Transactional
    public BigDecimal useVoucher(String code, String userId, String orderId, BigDecimal orderTotal) {
        // 1. Lấy thông tin Voucher để tính toán tiền (Chỉ Read, không Lock DB)
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher không tìm thấy"));

        // 2. Validate điều kiện cơ bản (Ngày giờ, giá trị đơn hàng...)
        validateVoucher(voucher, orderTotal);

        // 3. GỌI LUA SCRIPT ĐỂ TRỪ KHO VÀ CHECK USER (QUAN TRỌNG)
        // Hàm này trả về: 1 (OK), -1 (Hết lượt), -2 (User đã dùng rồi)
        int result = redisService.useVoucherWithLua(code, userId);

        if (result == -1) {
            throw new IllegalArgumentException("Voucher đã hết lượt sử dụng (Hết kho).");
        }
        if (result == -2) {
            throw new IllegalArgumentException("Bạn đã sử dụng voucher này rồi.");
        }

        // 4. Nếu Redis OK -> Tính toán tiền giảm
        BigDecimal discountAmount = computeDiscountAmount(voucher, orderTotal);

        // 5. Lưu lịch sử dùng vào DB (Để tra cứu)
        // LƯU Ý: KHÔNG update voucher.setUsageCount() ở đây.
        // Việc update UsageCount để cho Job đồng bộ lo.
        VoucherUsage usage = VoucherUsage.builder()
                .voucherId(voucher.getVoucherId())
                .userId(userId)
                .orderId(orderId)
                .discountAmount(discountAmount)
                .usedAt(LocalDateTime.now())
                .build();
        voucherUsageRepository.save(usage);

        return discountAmount;
    }

    @Override
    @Transactional
    public void revertVoucher(String code, String userId, String orderId) {
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher không tồn tại"));

        VoucherUsage usage = voucherUsageRepository.findByVoucherIdAndOrderId(voucher.getVoucherId(), orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch sử dùng voucher"));

        // 1. Hoàn lại Redis (Quan trọng nhất)
        redisService.revertVoucherWithLua(code, userId);

        // 2. Xóa lịch sử dùng trong DB
        voucherUsageRepository.delete(usage);

        // Lưu ý: Không cần trừ usageCount DB thủ công, Job sync sẽ tự sửa lại con số này sau 1 phút.
    }

    @Override
    @Transactional // Quản lý giao dịch tại Service
    public void syncVoucherUsageFromRedisToDb() {
        ScanOptions options = ScanOptions.scanOptions().match("voucher_qty:*").count(100).build();

        try (Cursor<byte[]> cursor = redisTemplate.getConnectionFactory().getConnection().scan(options)) {
            while (cursor.hasNext()) {
                String key = new String(cursor.next());
                String voucherCode = key.replace("voucher_qty:", "");

                Object value = redisTemplate.opsForValue().get(key);
                if (value == null) continue;

                int remainingInRedis;
                try {
                    remainingInRedis = Integer.parseInt(value.toString());
                } catch (NumberFormatException e) {
                    continue;
                }

                voucherRepository.findByCode(voucherCode).ifPresent(voucher -> {
                    // Logic chuẩn: Used = Total - Remaining
                    int currentUsage = voucher.getUsageLimit() - remainingInRedis;

                    if (currentUsage != voucher.getUsageCount()) {
                        if (currentUsage < 0) currentUsage = 0;
                        voucher.setUsageCount(currentUsage);
                        voucherRepository.save(voucher);
                        log.debug("Đã đồng bộ Voucher {}", voucherCode);
                    }
                });
            }
        } catch (Exception e) {
            log.error("Lỗi sync voucher: {}", e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void restoreMissingCache() {
        log.info("---- AUTO RECOVERY: Kiểm tra và khôi phục Cache Voucher ----");
        List<Voucher> activeVouchers = voucherRepository.findAllActiveVouchers(LocalDateTime.now());

        for (Voucher voucher : activeVouchers) {
            // 1. KHÔI PHỤC TỒN KHO
            String stockKey = "voucher_qty:" + voucher.getCode();
            if (!redisService.hasKey(stockKey)) {
                try {
                    int remaining = voucher.getUsageLimit() - voucher.getUsageCount();
                    if (remaining < 0) remaining = 0;

                    redisService.setVoucherStock(voucher.getCode(), remaining);
                    log.warn("Đã khôi phục STOCK cho Voucher: {}", voucher.getCode());
                } catch (Exception e) {
                    log.error("Lỗi khôi phục Voucher Stock {}: {}", voucher.getCode(), e.getMessage());
                }
            }

            // 2. [MỚI] KHÔI PHỤC LỊCH SỬ NGƯỜI DÙNG
            String userHistoryKey = "voucher_users:" + voucher.getCode();
            if (!redisService.hasKey(userHistoryKey)) {
                try {
                    List<String> usedUsers = orderRepository.findUserIdsByVoucherCode(voucher.getCode());

                    if (!usedUsers.isEmpty()) {
                        redisService.addUserHistoryToSet(userHistoryKey, new HashSet<>(usedUsers));
                        log.warn("Đã khôi phục USER HISTORY cho Voucher: {} ({} users)", voucher.getCode(), usedUsers.size());
                    }
                } catch (Exception e) {
                    log.error("Lỗi khôi phục Voucher Users {}: {}", voucher.getCode(), e.getMessage());
                }
            }
        }
    }

    // --- CÁC HÀM KHÁC GIỮ NGUYÊN ---

    @Override
    public List<VoucherResponse> getAllActiveVouchers() {
        LocalDateTime now = LocalDateTime.now();
        return voucherMapper.toResponseList(
                voucherRepository.findByIsActiveTrueAndStartDateBeforeAndEndDateAfter(now, now)
        );
    }

    @Override
    public List<VoucherResponse> getAllVouchers() {
        return voucherMapper.toResponseList(voucherRepository.findAll());
    }

    @Override
    @Transactional
    public void deleteVoucherById(String id) {
        Voucher voucher = voucherRepository.findById(id)
                .orElseThrow(()-> new ResourceNotFoundException("không tìm thấy voucher"));
        String cacheKey = "voucher_info::" + voucher.getCode();

        // Xóa cả thông tin và số lượng
        redisTemplate.delete(cacheKey);
        redisTemplate.delete("voucher_qty:" + voucher.getCode());

        voucher.setIsActive(false);
        voucherRepository.save(voucher);
    }

    @Override
    public Integer getRemainingQuantity(String code) {
        String redisKey = "voucher_qty:" + code;
        if (redisService.hasKey(redisKey)) {
            return (Integer) redisService.get(redisKey);
        }
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher not found"));
        int remaining = voucher.getUsageLimit() - voucher.getUsageCount();
        if (remaining < 0) remaining = 0;
        redisService.set(redisKey, remaining);
        return remaining;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "voucher_info", key = "#code")
    public VoucherResponse getVoucherByCode(String code) {
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Mã giảm giá không tồn tại"));
        return voucherMapper.toResponse(voucher);
    }

    @Override
    public BigDecimal calculateDiscount(String code, BigDecimal orderTotal) {
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Mã voucher không tồn tại"));
        validateVoucher(voucher, orderTotal);
        return computeDiscountAmount(voucher, orderTotal);
    }

    // --- HELPER METHODS ---

    private BigDecimal computeDiscountAmount(Voucher voucher, BigDecimal orderTotal) {
        BigDecimal discountAmount;
        if (voucher.getDiscountType() == DiscountType.FIXED_AMOUNT) {
            discountAmount = voucher.getDiscountValue();
        } else {
            discountAmount = orderTotal.multiply(voucher.getDiscountValue())
                    .divide(BigDecimal.valueOf(100));
            if (voucher.getMaxDiscountAmount() != null
                    && discountAmount.compareTo(voucher.getMaxDiscountAmount()) > 0) {
                discountAmount = voucher.getMaxDiscountAmount();
            }
        }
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
        // BỎ CHECK usageCount Ở ĐÂY NẾU DÙNG REDIS
        // Vì số liệu DB (usageCount) có thể cập nhật chậm hơn Redis
        // if (voucher.getUsageCount() >= voucher.getUsageLimit()) { ... }

        if (orderTotal.compareTo(voucher.getMinOrderValue()) < 0) {
            throw new IllegalArgumentException("Đơn hàng chưa đạt giá trị tối thiểu: " + voucher.getMinOrderValue());
        }
    }
    @Override
    @Transactional(readOnly = true)
    public void adminReloadVoucherCache() {
        log.warn("ADMIN ACTION: Bắt đầu nạp lại toàn bộ Cache Voucher...");

        // 1. Lấy tất cả Voucher đang hiệu lực
        List<Voucher> activeVouchers = voucherRepository.findAllActiveVouchers(LocalDateTime.now());

        int countSuccess = 0;

        for (Voucher voucher : activeVouchers) {
            try {
                // --- BƯỚC 1: NẠP STOCK ---
                int remaining = voucher.getUsageLimit() - voucher.getUsageCount();
                if (remaining < 0) remaining = 0;

                redisService.setVoucherStock(voucher.getCode(), remaining);

                // --- BƯỚC 2: NẠP THÔNG TIN VOUCHER (INFO) ---
                // Để hiển thị nhanh (Giảm giá bao nhiêu, điều kiện gì...)
                // Cần convert Entity sang Response DTO
                VoucherResponse dto = voucherMapper.toResponse(voucher);
                redisService.setVoucherInfo(voucher.getCode(), dto);

                // --- BƯỚC 3: NẠP LỊCH SỬ NGƯỜI DÙNG ---
                String userHistoryKey = "voucher_users:" + voucher.getCode();

                // Xóa cũ
                redisService.delete(userHistoryKey);

                // Lấy User từ DB
                List<String> usedUsers = orderRepository.findUserIdsByVoucherCode(voucher.getCode());

                // Nạp mới
                if (!usedUsers.isEmpty()) {
                    redisService.addUserHistoryToSet(userHistoryKey, new HashSet<>(usedUsers));
                }

                countSuccess++;
                log.info("-> Reload Voucher {}: Stock={}, Users={}", voucher.getCode(), remaining, usedUsers.size());

            } catch (Exception e) {
                log.error("-> Lỗi nạp Voucher {}: {}", voucher.getCode(), e.getMessage());
            }
        }
        log.info("ADMIN ACTION: Hoàn tất nạp Cache Voucher ({} mã).", countSuccess);
    }
}
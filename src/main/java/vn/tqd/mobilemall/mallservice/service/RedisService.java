package vn.tqd.mobilemall.mallservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate; // <--- IMPORT QUAN TRỌNG
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisService {
    // Dùng để lưu Object JSON (VD: Thông tin chi tiết Voucher)
    private final RedisTemplate<String, Object> redisTemplate;

    // [MỚI] Dùng để xử lý chuỗi và số đếm (Flash Sale, Voucher Stock)
    // Giúp tránh lỗi Serialization và lỗi biên dịch Generic
    private final StringRedisTemplate stringRedisTemplate;

    private static final String BEST_SELLER_KEY = "product:best_sellers";
    private static final String VOUCHER_KEY_PREFIX = "voucher_qty:";
    private static final String FLASH_SALE_KEY_PREFIX = "flash_sale_stock:";

    // ========================================================================
    // 1. CÁC HÀM CƠ BẢN (BASIC)
    // ========================================================================

    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    public void delete(String key) {
        redisTemplate.delete(key);
    }

    // ========================================================================
    // 2. FLASH SALE (LUA SCRIPT - PHIÊN BẢN SAFE MODE)
    // ========================================================================

    private final String FLASH_SALE_SCRIPT =
            "local stockKey = KEYS[1]; " +
                    "local userHistoryKey = KEYS[2]; " +
                    "local userId = ARGV[1]; " +
                    "local rawQty = ARGV[2]; " +

                    // 1. Validate Input
                    "if stockKey == nil then return -90; end; " +
                    "if userId == nil then return -91; end; " +

                    "local quantity = tonumber(rawQty); " +

                    // 2. Check đã mua chưa (Optional - uncomment nếu cần)
//                     "if redis.call('sismember', userHistoryKey, userId) == 1 then return -2; end; " +

                    // 3. Lấy tồn kho
                    "local data = redis.call('get', stockKey); " +
                    "if data == false or data == nil then return -99; end; " + // Không tìm thấy Key

                    // --- XỬ LÝ FORMAT DỮ LIỆU ---
                    // Loại bỏ dấu ngoặc kép nếu có (do Json serialization)
                    "local cleanData = string.gsub(data, '\"', ''); " +
                    "local currentStock = tonumber(cleanData); " +

                    "if currentStock == nil then return -88; end; " + // Data rác không parse được số

                    // 4. Logic trừ kho
                    "if currentStock < quantity then " +
                    "   return -1; " + // Hết hàng
                    "end; " +

                    // 5. UPDATE STOCK (Dùng SET thay vì DECRBY để an toàn với mọi format)
                    "local newStock = currentStock - quantity; " +
                    "redis.call('set', stockKey, newStock); " +
                    "redis.call('sadd', userHistoryKey, userId); " +

                    "return 1;";

    public int buyFlashSaleItemWithLua(String itemId, String userId, int quantity) {
        String stockKey = FLASH_SALE_KEY_PREFIX + itemId;
        String userHistoryKey = "flash_sale_users:" + itemId;
        log.info("Checking Redis Key: {}", stockKey);
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(FLASH_SALE_SCRIPT);
        script.setResultType(Long.class);

        try {
            // [SỬA LỖI COMPILER]: Dùng stringRedisTemplate
            // Nó tự hiểu Input/Output là String, không cần ép kiểu Serializer thủ công nữa
            Long result = stringRedisTemplate.execute(
                    script,
                    List.of(stockKey, userHistoryKey),
                    userId,
                    String.valueOf(quantity)
            );
            return result != null ? result.intValue() : -1;
        } catch (Exception e) {
            log.error("LỖI LUA SCRIPT FlashSale: Key={}, User={}, Qty={}, Error={}", stockKey, userId, quantity, e.getMessage());
            throw new RuntimeException("Lỗi xử lý kho Redis: " + e.getMessage());
        }
    }

    public void revertFlashSaleItemWithLua(String itemId, String userId, int quantity) {
        String REVERT_SCRIPT =
                "if redis.call('exists', KEYS[1]) == 1 then " +
                        "   redis.call('incrby', KEYS[1], ARGV[2]); " +
                        "   redis.call('srem', KEYS[2], ARGV[1]); " +
                        "end; return 1;";

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(REVERT_SCRIPT);
        script.setResultType(Long.class);

        try {
            // Dùng stringRedisTemplate
            stringRedisTemplate.execute(
                    script,
                    List.of(FLASH_SALE_KEY_PREFIX + itemId, "flash_sale_users:" + itemId),
                    userId,
                    String.valueOf(quantity)
            );
        } catch (Exception e) {
            log.error("Lỗi Revert FlashSale: {}", e.getMessage());
        }
    }

    // ========================================================================
    // 3. VOUCHER (LUA SCRIPT - SAFE MODE)
    // ========================================================================

    private final String VOUCHER_SCRIPT =
            "local qtyKey = KEYS[1]; " +
                    "local userHistoryKey = KEYS[2]; " +
                    "local userId = ARGV[1]; " +

                    "if redis.call('sismember', userHistoryKey, userId) == 1 then return -2; end; " +

                    "local data = redis.call('get', qtyKey); " +
                    "if data == false or data == nil then return -1; end; " +

                    // Fix lỗi JSON cho Voucher
                    "local cleanData = string.gsub(data, '\"', ''); " +
                    "local currentQty = tonumber(cleanData); " +

                    "if currentQty == nil or currentQty <= 0 then return -1; end; " +

                    "redis.call('decr', qtyKey); " +
                    "redis.call('sadd', userHistoryKey, userId); " +
                    "return 1;";

    public int useVoucherWithLua(String code, String userId) {
        String qtyKey = VOUCHER_KEY_PREFIX + code;
        String userHistoryKey = "voucher_users:" + code;

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(VOUCHER_SCRIPT);
        script.setResultType(Long.class);

        // Dùng stringRedisTemplate
        Long result = stringRedisTemplate.execute(
                script,
                List.of(qtyKey, userHistoryKey),
                userId
        );
        return result != null ? result.intValue() : -1;
    }

    public void revertVoucherWithLua(String code, String userId) {
        String qtyKey = VOUCHER_KEY_PREFIX + code;
        String userHistoryKey = "voucher_users:" + code;

        String REVERT_SCRIPT =
                "if redis.call('exists', KEYS[1]) == 1 then " +
                        "   redis.call('incr', KEYS[1]); " +
                        "   redis.call('srem', KEYS[2], ARGV[1]); " +
                        "end; return 1;";

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(REVERT_SCRIPT);
        script.setResultType(Long.class);

        // Dùng stringRedisTemplate
        stringRedisTemplate.execute(
                script,
                List.of(qtyKey, userHistoryKey),
                userId
        );
    }

    // ========================================================================
    // 4. BEST SELLER
    // ========================================================================

    public void incrementSoldQuantity(String skuId, int quantity) {
        redisTemplate.opsForZSet().incrementScore(BEST_SELLER_KEY, skuId, quantity);
    }

    public int getSoldQuantity(String skuId) {
        Double score = redisTemplate.opsForZSet().score(BEST_SELLER_KEY, skuId);
        return score != null ? score.intValue() : 0;
    }

    public Set<Object> getTopSellingSkuIds(int limit) {
        return redisTemplate.opsForZSet().reverseRange(BEST_SELLER_KEY, 0, limit - 1);
    }

    // ========================================================================
    // 5. CACHE WARMING (NẠP DỮ LIỆU)
    // ========================================================================

    public void setVoucherStock(String code, int remainingQuantity) {
        String key = VOUCHER_KEY_PREFIX + code;
        // Dùng stringRedisTemplate để đảm bảo lưu số "10" sạch, không có ngoặc kép
        stringRedisTemplate.opsForValue().set(key, String.valueOf(remainingQuantity));
        redisTemplate.expire(VOUCHER_KEY_PREFIX, Duration.ofDays(365));
    }

    public void setFlashSaleStock(String itemId, int remainingQuantity) {
        String key = FLASH_SALE_KEY_PREFIX + itemId;
        // Dùng stringRedisTemplate để đảm bảo lưu số "10" sạch
        stringRedisTemplate.opsForValue().set(key, String.valueOf(remainingQuantity));
        redisTemplate.expire(FLASH_SALE_KEY_PREFIX, Duration.ofDays(15));
    }
    public int getFlashSaleStock(String itemId) {
        Double score = redisTemplate.opsForZSet().score(FLASH_SALE_KEY_PREFIX, itemId);
        return score != null ? score.intValue() : 0;
    }
    public void setVoucherInfo(String code, Object voucherResponse) {
        String key = "voucher_info::" + code;
        // Object phức tạp thì vẫn dùng redisTemplate (Jackson Serializer)
        redisTemplate.opsForValue().set(key, voucherResponse);
        redisTemplate.expire(key, Duration.ofDays(15));
    }
    // ========================================================================
    // 6. CACHE WARMING HISTORY (NẠP LỊCH SỬ NGƯỜI DÙNG)
    // ========================================================================

    /**
     * Nạp danh sách User đã mua vào Redis Set
     * Dùng cho cả Flash Sale và Voucher
     */
    public void addUserHistoryToSet(String key, Set<String> userIds) {
        if (userIds == null || userIds.isEmpty()) return;

        // Chuyển Set thành Array để nạp batch (nhanh hơn loop từng cái)
        String[] usersArray = userIds.toArray(new String[0]);

        // Dùng StringRedisTemplate
        stringRedisTemplate.opsForSet().add(key, usersArray);
    }
    /**
     * Kiểm tra xem Key Best Seller có tồn tại không
     */
    public boolean hasBestSellerData() {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BEST_SELLER_KEY));
    }

    /**
     * Hàm set điểm số (dùng cho việc nạp lại)
     */
    public void setSoldQuantityScore(String skuId, int quantity) {
        // Dùng ZADD để ghi đè hoặc tạo mới
        redisTemplate.opsForZSet().add(BEST_SELLER_KEY, skuId, quantity);
        redisTemplate.persist(BEST_SELLER_KEY);
    }
}
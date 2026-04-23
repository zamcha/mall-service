package vn.tqd.mobilemall.mallservice.promotion_service.service.impls;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.tqd.mobilemall.mallservice.order_service.repository.OrderItemRepository;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSummaryResponse;
import vn.tqd.mobilemall.mallservice.production_service.repository.ProductRepository;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductService;
import vn.tqd.mobilemall.mallservice.production_service.service.ProductSkuService;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.ProductSkuResponse;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.AddProductToFlashSaleRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.CreateFlashSaleRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.FlashSaleResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSale;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSaleItem;
import vn.tqd.mobilemall.mallservice.promotion_service.mapper.FlashSaleMapper;
import vn.tqd.mobilemall.mallservice.promotion_service.repository.FlashSaleItemRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.repository.FlashSaleRepository;
import vn.tqd.mobilemall.mallservice.promotion_service.service.FlashSaleService;
import vn.tqd.mobilemall.mallservice.service.RedisService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FlashSaleServiceImpl implements FlashSaleService {

    private final FlashSaleRepository flashSaleRepository;
    private final FlashSaleItemRepository flashSaleItemRepository;
    private final FlashSaleMapper flashSaleMapper;
    private final ProductSkuService productSkuService;
    private final RedisService redisService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final OrderItemRepository orderItemRepository;
    private final ProductService productService;

    @Override
    @Transactional
    public FlashSaleResponse createFlashSale(CreateFlashSaleRequest request) {
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("Thời gian kết thúc phải sau thời gian bắt đầu");
        }
        FlashSale flashSale = FlashSale.builder()
                .name(request.getName())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .isActive(true)
                .build();
        FlashSale savedFlashSale = flashSaleRepository.save(flashSale);
        return flashSaleMapper.toResponse(savedFlashSale);
    }

    @Override
    @Transactional
    public void addItemsToFlashSale(String flashSaleId, List<AddProductToFlashSaleRequest> items) {
        FlashSale flashSale = flashSaleRepository.findById(flashSaleId)
                .orElseThrow(() -> new ResourceNotFoundException("Flash Sale không tồn tại với ID: " + flashSaleId));

        List<FlashSaleItem> entitiesToSave = new ArrayList<>();

        for (AddProductToFlashSaleRequest itemReq : items) {
            try {
                if (flashSaleItemRepository.existsByFlashSaleIdAndProductSkuId(flashSaleId, itemReq.getProductSkuId())) {
                    log.warn("Sản phẩm {} đã có trong phiên này, bỏ qua.", itemReq.getProductSkuId());
                    continue;
                }
                ProductSkuResponse skuInfo = productSkuService.getSkuById(itemReq.getProductSkuId());
                if (skuInfo == null) {
                    log.warn("Không tìm thấy SKU ID: {}", itemReq.getProductSkuId());
                    continue;
                }
                if (itemReq.getSalePrice().compareTo(skuInfo.getPrice()) >= 0) {
                    throw new IllegalArgumentException("Giá Flash Sale phải nhỏ hơn giá gốc (SKU: " + skuInfo.getSkuCode() + ")");
                }
                if (itemReq.getQuantity() > skuInfo.getStockQuantity()) {
                    throw new IllegalArgumentException("Số lượng Flash Sale (" + itemReq.getQuantity() +
                            ") vượt quá tồn kho thực tế (" + skuInfo.getStockQuantity() + ")");
                }

                FlashSaleItem itemEntity = FlashSaleItem.builder()
                        .flashSale(flashSale)
                        .productSkuId(itemReq.getProductSkuId())
                        .originalPrice(skuInfo.getPrice())
                        .salePrice(itemReq.getSalePrice())
                        .totalQuantity(itemReq.getQuantity())
                        .soldQuantity(0)
                        .build();

                entitiesToSave.add(itemEntity);

            } catch (Exception e) {
                log.error("Lỗi thêm SP {}: {}", itemReq.getProductSkuId(), e.getMessage());
                throw new RuntimeException("Lỗi thêm sản phẩm: " + e.getMessage());
            }
        }

        if (!entitiesToSave.isEmpty()) {
            List<FlashSaleItem> savedItems = flashSaleItemRepository.saveAll(entitiesToSave);

            // 7. Lưu tồn kho vào Redis (Dùng hàm setFlashSaleStock chuẩn trong RedisService)
            for (FlashSaleItem savedItem : savedItems) {
                redisService.setFlashSaleStock(savedItem.getId(), savedItem.getTotalQuantity());
            }
        }
    }

    @Override
    @Transactional
    public void toggleStatus(String id, Boolean isActive) {
        FlashSale flashSale = flashSaleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Flash Sale không tồn tại"));
        flashSale.setIsActive(isActive);
        flashSaleRepository.save(flashSale);
    }

    @Override
    public FlashSaleResponse getFlashSaleById(String id) {
        FlashSale flashSale = flashSaleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Flash Sale không tồn tại"));
        return flashSaleMapper.toResponse(flashSale);
    }

    @Override
    public Page<FlashSaleResponse> getAllFlashSales(Pageable pageable) {
        return flashSaleRepository.findAll(pageable).map(flashSaleMapper::toResponse);
    }

    @Override
    public FlashSaleItem getActiveFlashSaleItem(String skuId) {
        return flashSaleItemRepository.findActiveItemBySkuId(skuId).orElse(null);
    }

    @Override
    @Transactional
    public void increaseSoldQuantity(String itemId, int quantity) {
        FlashSaleItem item = flashSaleItemRepository.findById(itemId).orElseThrow();
        if (item.getSoldQuantity() + quantity > item.getTotalQuantity()) {
            throw new RuntimeException("Flash Sale đã hết suất cho sản phẩm này!");
        }
        item.setSoldQuantity(item.getSoldQuantity() + quantity);
        flashSaleItemRepository.save(item);
    }

    @Override
    @Transactional
    public void restoreSoldQuantity(String flashSaleItemId, int quantity) {
        FlashSaleItem item = flashSaleItemRepository.findById(flashSaleItemId).orElse(null);
        if (item != null) {
            int newSoldQty = item.getSoldQuantity() - quantity;
            item.setSoldQuantity(Math.max(newSoldQty, 0));
            flashSaleItemRepository.save(item);
        }
    }

    @Override
    public Integer getRealTimeStock(String itemId) {
        String redisKey = "flash_sale_stock:" + itemId;
        if (redisService.hasKey(redisKey)) {
            return (Integer) redisService.get(redisKey);
        }
        FlashSaleItem item = flashSaleItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
        int currentStock = item.getTotalQuantity() - item.getSoldQuantity();
        redisService.setFlashSaleStock(itemId, currentStock);
        return currentStock;
    }

    @Override
    public List<FlashSaleResponse> getUpcomingFlashSales() {
        LocalDateTime now = LocalDateTime.now();
        List<FlashSale> activeFlashSales = flashSaleRepository
                .findAllByIsActiveTrueAndEndDateAfterOrderByStartDateAsc(now);

        List<FlashSaleResponse> responses = activeFlashSales.stream()
                .map(flashSale -> {
                    FlashSaleResponse response = flashSaleMapper.toResponse(flashSale);

                    if (response.getItems() != null) {
                        response.getItems().forEach(item -> {
                            ProductSkuResponse productSkuResponse = productSkuService.getSkuById(item.getProductSkuId());

                            // map dữ liệu từ summary vào từng item
                            item.setProductName(productSkuResponse.getProductName());
                            item.setBrandName(productSkuResponse.getBrandName());
                            item.setCategoryName(productSkuResponse.getCategoryName());
                            item.setThumbnailUrl(productSkuResponse.getThumbnailUrl());
                            item.setSkuCode(productSkuResponse.getSkuCode());
                            item.setProductSlug(productSkuResponse.getProductSlug());
                        });
                    }

                    return response;
                })
                .collect(Collectors.toList());

        return responses;

    };


    @Override
    @Transactional
    public void syncStockFromRedisToDb() {
        ScanOptions options = ScanOptions.scanOptions().match("flash_sale_stock:*").count(100).build();
        try (Cursor<byte[]> cursor = redisTemplate.getConnectionFactory().getConnection().scan(options)) {
            while (cursor.hasNext()) {
                String key = new String(cursor.next());
                String itemId = key.replace("flash_sale_stock:", "");
                Object value = redisTemplate.opsForValue().get(key);
                if (value == null) continue;

                int stockLeftInRedis;
                try {
                    stockLeftInRedis = Integer.parseInt(value.toString());
                } catch (NumberFormatException e) {
                    continue;
                }

                flashSaleItemRepository.findById(itemId).ifPresent(item -> {
                    int currentSold = item.getTotalQuantity() - stockLeftInRedis;
                    if (currentSold != item.getSoldQuantity()) {
                        item.setSoldQuantity(currentSold);
                        flashSaleItemRepository.save(item);
                        log.debug("Đã đồng bộ Item {}: Redis còn {} -> DB Sold {}", itemId, stockLeftInRedis, currentSold);
                    }
                });
            }
        } catch (Exception e) {
            log.error("Lỗi sync Flash Sale: {}", e.getMessage());
        }
    }

    // =========================================================================
    // CÁC HÀM MỚI CHO CACHE WARMING & ADMIN
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public void reloadFlashSaleCache() {
        log.info("---- MANUAL SYNC: Nạp lại Cache Flash Sale từ DB ----");
        List<FlashSaleItem> activeItems = flashSaleItemRepository.findAllActiveFlashSaleItems(LocalDateTime.now());

        if (activeItems.isEmpty()) {
            log.info("Không có sản phẩm Flash Sale nào cần nạp.");
            return;
        }

        for (FlashSaleItem item : activeItems) {
            try {
                // Tính tồn kho thực tế: Total - Sold
                int remaining = item.getTotalQuantity() - item.getSoldQuantity();
                if (remaining < 0) remaining = 0;

                // Ghi đè vào Redis
                redisService.setFlashSaleStock(item.getId(), remaining);
                log.info("Đã nạp lại FlashSale Item: {} - Stock: {}", item.getId(), remaining);
            } catch (Exception e) {
                log.error("Lỗi nạp cache FlashSale {}: {}", item.getId(), e.getMessage());
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void restoreMissingCache() {
        log.info("---- AUTO RECOVERY: Kiểm tra và khôi phục Cache Flash Sale ----");
        List<FlashSaleItem> activeItems = flashSaleItemRepository.findAllActiveFlashSaleItems(LocalDateTime.now());

        for (FlashSaleItem item : activeItems) {
            // 1. KHÔI PHỤC TỒN KHO (STOCK)
            String stockKey = "flash_sale_stock:" + item.getId();
            if (!redisService.hasKey(stockKey)) {
                try {
                    int remaining = item.getTotalQuantity() - item.getSoldQuantity();
                    if (remaining < 0) remaining = 0;

                    redisService.setFlashSaleStock(item.getId(), remaining);
                    log.warn("Đã khôi phục STOCK cho Item: {}", item.getId());
                } catch (Exception e) {
                    log.error("Lỗi khôi phục Stock {}: {}", item.getId(), e.getMessage());
                }
            }

            // 2. [MỚI] KHÔI PHỤC LỊCH SỬ NGƯỜI MUA (USER HISTORY)
            String userHistoryKey = "flash_sale_users:" + item.getId();
            if (!redisService.hasKey(userHistoryKey)) {
                try {
                    // Lấy danh sách những người đã mua từ DB
                    List<String> buyers = orderItemRepository.findUserIdsByFlashSaleItem(item.getId());

                    if (!buyers.isEmpty()) {
                        redisService.addUserHistoryToSet(userHistoryKey, new HashSet<>(buyers));
                        log.warn("Đã khôi phục USER HISTORY cho Item: {} ({} users)", item.getId(), buyers.size());
                    }
                } catch (Exception e) {
                    log.error("Lỗi khôi phục User History {}: {}", item.getId(), e.getMessage());
                }
            }
        }
    }
    // [THỰC TẾ]: Hàm cứu hộ khẩn cấp (Recalculate)
    // Dùng khi: Redis sập, mất hết dữ liệu, sync bị lỗi -> Số liệu lung tung.
    // Admin gọi API này để hệ thống tự đếm lại từ bảng Order và sửa lại tất cả.
    @Override
    @Transactional
    public void recalculateStock(String flashSaleItemId) {
        log.info("---- RECOVERY: Đang tính toán lại tồn kho từ Đơn hàng thực tế cho Item {} ----", flashSaleItemId);

        FlashSaleItem item = flashSaleItemRepository.findById(flashSaleItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));

        // 1. Nguồn sự thật (Source of Truth) là bảng ORDER, không phải Redis, không phải bảng Item
        // Hàm sumSoldQuantityByFlashSaleItemId bạn cần viết trong OrderItemRepository
        int realSoldQuantity = orderItemRepository.sumSoldQuantityByFlashSaleItemId(flashSaleItemId);

        // 2. Cập nhật lại DB
        item.setSoldQuantity(realSoldQuantity);
        flashSaleItemRepository.save(item);

        // 3. Cập nhật lại Redis (Reset lại bộ đếm cho đúng)
        int remaining = item.getTotalQuantity() - realSoldQuantity;
        if (remaining < 0) remaining = 0;

        redisService.setFlashSaleStock(flashSaleItemId, remaining);

        log.info("-> Đã sửa lại dữ liệu chuẩn: Sold={}, Remaining={}", realSoldQuantity, remaining);
    }
    @Override
    @Transactional(readOnly = true)
    public void adminReloadFlashSaleCache() {
        log.warn("ADMIN ACTION: Bắt đầu nạp lại toàn bộ Cache Flash Sale...");

        // 1. Lấy tất cả Flash Sale đang chạy (Hoặc sắp chạy)
        List<FlashSaleItem> activeItems = flashSaleItemRepository.findAllActiveFlashSaleItems(LocalDateTime.now());

        int countSuccess = 0;

        for (FlashSaleItem item : activeItems) {
            try {
                // --- BƯỚC 1: NẠP STOCK (SỐ LƯỢNG TỒN) ---
                // Tính toán từ DB: Tổng - Đã bán
                int remaining = item.getTotalQuantity() - item.getSoldQuantity();
                if (remaining < 0) remaining = 0;

                // Ghi đè vào Redis (Hàm này dùng StringRedisTemplate như đã sửa)
                redisService.setFlashSaleStock(item.getId(), remaining);

                // --- BƯỚC 2: NẠP LỊCH SỬ NGƯỜI MUA (QUAN TRỌNG) ---
                String userHistoryKey = "flash_sale_users:" + item.getId();

                // Xóa Set cũ đi để đảm bảo sạch sẽ
                redisService.delete(userHistoryKey);

                // Lấy danh sách user thực tế từ DB
                List<String> buyers = orderItemRepository.findUserIdsByFlashSaleItem(item.getId());

                // Nạp vào Redis Set
                if (!buyers.isEmpty()) {
                    redisService.addUserHistoryToSet(userHistoryKey, new HashSet<>(buyers));
                }

                countSuccess++;
                log.info("-> Reload Item {}: Stock={}, Users={}", item.getId(), remaining, buyers.size());

            } catch (Exception e) {
                log.error("-> Lỗi nạp Item {}: {}", item.getId(), e.getMessage());
            }
        }
        log.info("ADMIN ACTION: Hoàn tất nạp Cache Flash Sale ({} items).", countSuccess);
    }
}
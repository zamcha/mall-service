package vn.tqd.mobilemall.mallservice.promotion_service.service.impls;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Import Service nội bộ thay vì Client
import vn.tqd.mobilemall.mallservice.production_service.service.ProductSkuService;
// Import DTO của Product Service (Bạn cần đảm bảo class này public)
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

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class FlashSaleServiceImpl implements FlashSaleService {

    private final FlashSaleRepository flashSaleRepository;
    private final FlashSaleItemRepository flashSaleItemRepository;
    private final FlashSaleMapper flashSaleMapper;

    // GỌI TRỰC TIẾP SERVICE NỘI BỘ (Tối ưu cho Monolith)
    private final ProductSkuService productSkuService;

    @Override
    @Transactional
    public FlashSaleResponse createFlashSale(CreateFlashSaleRequest request) {
        // 1. Validate thời gian
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("Thời gian kết thúc phải sau thời gian bắt đầu");
        }

        // 2. Tạo Entity
        FlashSale flashSale = FlashSale.builder()
                .name(request.getName())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .isActive(true) // Mặc định bật
                .build();

        FlashSale savedFlashSale = flashSaleRepository.save(flashSale);

        return flashSaleMapper.toResponse(savedFlashSale);
    }

    @Override
    @Transactional
    public void addItemsToFlashSale(String flashSaleId, List<AddProductToFlashSaleRequest> items) {
        // 1. Tìm Flash Sale
        FlashSale flashSale = flashSaleRepository.findById(flashSaleId)
                .orElseThrow(() -> new ResourceNotFoundException("Flash Sale không tồn tại với ID: " + flashSaleId));

        List<FlashSaleItem> entitiesToSave = new ArrayList<>();

        for (AddProductToFlashSaleRequest itemReq : items) {
            try {
                // 2. Check trùng lặp trong cùng 1 phiên
                if (flashSaleItemRepository.existsByFlashSaleIdAndProductSkuId(flashSaleId, itemReq.getProductSkuId())) {
                    log.warn("Sản phẩm {} đã có trong phiên này, bỏ qua.", itemReq.getProductSkuId());
                    continue;
                }

                // 3. GỌI SERVICE NỘI BỘ lấy thông tin SKU
                // Bạn cần đảm bảo ProductSkuService có hàm này và trả về DTO
                ProductSkuResponse skuInfo = productSkuService.getSkuDtoById(itemReq.getProductSkuId());

                if (skuInfo == null) {
                    log.warn("Không tìm thấy SKU ID: {}", itemReq.getProductSkuId());
                    continue;
                }

                // 4. Validate Giá (Giá Sale < Giá Gốc)
                if (itemReq.getSalePrice().compareTo(skuInfo.getPrice()) >= 0) {
                    throw new IllegalArgumentException("Giá Flash Sale phải nhỏ hơn giá gốc (SKU: " + skuInfo.getSkuCode() + ")");
                }

                // 5. Validate Số lượng (Flash Sale <= Tồn kho thực tế)
                if (itemReq.getQuantity() > skuInfo.getStockQuantity()) {
                    throw new IllegalArgumentException("Số lượng Flash Sale (" + itemReq.getQuantity() +
                            ") vượt quá tồn kho thực tế (" + skuInfo.getStockQuantity() + ")");
                }

                // 6. Tạo Entity FlashSaleItem
                FlashSaleItem itemEntity = FlashSaleItem.builder()
                        .flashSale(flashSale)
                        .productSkuId(itemReq.getProductSkuId())
                        .originalPrice(skuInfo.getPrice()) // Snapshot giá gốc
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
            flashSaleItemRepository.saveAll(entitiesToSave);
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
        return flashSaleRepository.findAll(pageable)
                .map(flashSaleMapper::toResponse);
    }

    @Override
    public FlashSaleItem getActiveFlashSaleItem(String skuId) {
        return flashSaleItemRepository.findActiveItemBySkuId(skuId).orElse(null);
    }
    @Override
    @Transactional
    public void increaseSoldQuantity(String itemId, int quantity) {
        FlashSaleItem item = flashSaleItemRepository.findById(itemId).orElseThrow();
        // Check xem còn đủ suất không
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

        // Chỉ hoàn lại nếu item đó còn tồn tại
        if (item != null) {
            int newSoldQty = item.getSoldQuantity() - quantity;
            // Đảm bảo không bị âm (phòng trường hợp lỗi data đâu đó)
            item.setSoldQuantity(Math.max(newSoldQty, 0));
            flashSaleItemRepository.save(item);
        }
    }
}
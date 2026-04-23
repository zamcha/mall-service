package vn.tqd.mobilemall.mallservice.promotion_service.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.AddProductToFlashSaleRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.CreateFlashSaleRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.FlashSaleResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.FlashSaleItem;

import java.util.List;

public interface FlashSaleService {

    // Tạo phiên Flash Sale mới
    FlashSaleResponse createFlashSale(CreateFlashSaleRequest request);

    // Thêm sản phẩm vào phiên (Có check giá và tồn kho)
    void addItemsToFlashSale(String flashSaleId, List<AddProductToFlashSaleRequest> items);

    // Bật/Tắt phiên thủ công
    void toggleStatus(String id, Boolean isActive);

    // Lấy chi tiết phiên
    FlashSaleResponse getFlashSaleById(String id);

    // Lấy danh sách (Có phân trang để Admin dễ quản lý)
    Page<FlashSaleResponse> getAllFlashSales(Pageable pageable);
    FlashSaleItem getActiveFlashSaleItem(String skuId);
    void increaseSoldQuantity(String itemId, int quantity);
    void restoreSoldQuantity(String flashSaleItemId, int quantity);
    Integer getRealTimeStock(String itemId);
    List<FlashSaleResponse> getUpcomingFlashSales();
    void syncStockFromRedisToDb();
    // Nạp lại toàn bộ cache từ DB (Force Update - Dùng cho Admin)
    void reloadFlashSaleCache();

    // Khôi phục cache bị thiếu (Safe Update - Dùng cho Job/Startup)
    void restoreMissingCache();
    void recalculateStock(String flashSaleItemId);
    void adminReloadFlashSaleCache();
}
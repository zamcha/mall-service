package vn.tqd.mobilemall.mallservice.promotion_service.dto.request;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AddProductToFlashSaleRequest {
    private String productSkuId;     // SKU nào được sale
    private BigDecimal salePrice;    // Giá sale bao nhiêu
    private Integer quantity;        // Bán bao nhiêu cái
}

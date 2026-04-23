package vn.tqd.mobilemall.mallservice.production_service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSkuResponse implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    private String skuId;
    private String skuCode;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stockQuantity;
    private String imageUrl;
    private int soldQuantity;
    private String productName;
    private String productSlug;
    private String thumbnailUrl;
    private String brandName;
    private String categoryName;
    // --- BỔ SUNG THÔNG TIN FLASH SALE ---
    private boolean isFlashSale;          // Có đang flash sale không?
    private BigDecimal flashSalePrice;    // Giá Flash Sale
    private Integer flashSaleTotalQty;    // Tổng suất Flash Sale
    private Integer flashSaleSoldQty;     // Đã bán bao nhiêu suất

    // Trả về Map để Frontend render động (VD: Vòng lặp in ra Key: Value)
    private Map<String, Object> specs;
}
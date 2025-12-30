package vn.tqd.mobilemall.mallservice.production_service.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
public class ProductSkuResponse {
    private String skuId;
    private String skuCode;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stockQuantity;
    private String imageUrl;

    // Trả về Map để Frontend render động (VD: Vòng lặp in ra Key: Value)
    private Map<String, Object> specs;
}
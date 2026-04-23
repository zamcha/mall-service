package vn.tqd.mobilemall.mallservice.order_service.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
public class OrderItemResponse {
    private Long id;
    private String skuId;
    private String productName;
    private String thumbnailUrl;
    private Map<String, Object> skuInfo; // Cấu hình lúc mua
    private BigDecimal price;            // Giá lúc mua
    private Integer quantity;
    private BigDecimal subTotal;
}
package vn.tqd.mobilemall.mallservice.promotion_service.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddProductToFlashSaleRequest implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    private String productSkuId;     // SKU nào được sale
    private BigDecimal salePrice;    // Giá sale bao nhiêu
    private Integer quantity;        // Bán bao nhiêu cái
}

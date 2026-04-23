package vn.tqd.mobilemall.mallservice.production_service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSummaryResponse implements java.io.Serializable{
    private static final long serialVersionUID = 1L;
    private String id;
    private String name;
    private String slug;
    private String thumbnailUrl;

    // Hiển thị khoảng giá (VD: 20tr - 25tr) hoặc giá thấp nhất
    private BigDecimal minPrice;

    private String brandName;
    private String categoryName;

    private Boolean isSoldOut;
}
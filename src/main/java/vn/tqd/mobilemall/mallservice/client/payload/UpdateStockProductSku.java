package vn.tqd.mobilemall.mallservice.client.payload;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStockProductSku {
    private String skuId;
    private int stock;
}

package vn.tqd.mobilemall.mallservice.production_service.dto.response;

// Interface Projection để hứng dữ liệu Group By
public interface ISoldQtyProjection {
    String getSkuId();
    Integer getTotalSold();
}
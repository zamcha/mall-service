package vn.tqd.mobilemall.mallservice.promotion_service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.request.CreateVoucherRequest;
import vn.tqd.mobilemall.mallservice.promotion_service.dto.response.VoucherResponse;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.Voucher;

import java.util.List;

@Mapper(componentModel = "spring")
public interface VoucherMapper {

    @Mapping(target = "voucherId", ignore = true)
    @Mapping(target = "usageCount", constant = "0") // Mới tạo thì chưa ai dùng
    @Mapping(target = "isActive", constant = "true")
    Voucher toEntity(CreateVoucherRequest request);

    @Mapping(target = "id", source = "voucherId")
    VoucherResponse toResponse(Voucher voucher);

    List<VoucherResponse> toResponseList(List<Voucher> vouchers);
}
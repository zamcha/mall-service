package vn.tqd.mobilemall.mallservice.payment_service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentTransactionResponse;
import vn.tqd.mobilemall.mallservice.payment_service.entity.PaymentTransaction;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    // Map từ Entity sang DTO (Dùng khi xem lịch sử)
    PaymentTransactionResponse toResponse(PaymentTransaction entity);

    // Map danh sách
    List<PaymentTransactionResponse> toResponseList(List<PaymentTransaction> entities);
}
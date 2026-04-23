package vn.tqd.mobilemall.mallservice.promotion_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.tqd.mobilemall.mallservice.promotion_service.entity.VoucherUsage;

import java.util.List;
import java.util.Optional;

@Repository
public interface VoucherUsageRepository extends JpaRepository<VoucherUsage, String> {
    // Tìm lịch sử dùng của 1 user với 1 voucher cụ thể (để check limit_per_user)
    List<VoucherUsage> findByVoucherIdAndUserId(String voucherId, String userId);
    // Đếm số lần user đã dùng voucher này
    long countByVoucherIdAndUserId(String voucherId, String userId);
    Optional<VoucherUsage> findByVoucherIdAndOrderId(String voucherId, String orderId);
}
package vn.tqd.mobilemall.mallservice.order_service.entity.enums;

public enum OrderStatus {
    PENDING,    // Chờ thanh toán
    PAID,       // Đã thanh toán (chờ xử lý)
    SHIPPING,   // Đang giao
    COMPLETED,  // Hoàn thành
    CANCELLED,  // Đã hủy
    REFUNDED    // Hoàn tiền (nếu có)
}
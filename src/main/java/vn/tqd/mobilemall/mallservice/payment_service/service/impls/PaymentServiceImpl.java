package vn.tqd.mobilemall.mallservice.payment_service.service.impls;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.tqd.mobilemall.mallservice.client.NotificationClient;
import vn.tqd.mobilemall.mallservice.client.ShipmentClient;
import vn.tqd.mobilemall.mallservice.client.payload.NotificationRequest;
import vn.tqd.mobilemall.mallservice.client.payload.ShipmentRequest;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.order_service.entity.Order;
import vn.tqd.mobilemall.mallservice.order_service.entity.OrderItem;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.OrderStatus;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.PaymentMethod;
import vn.tqd.mobilemall.mallservice.order_service.repository.OrderRepository;
import vn.tqd.mobilemall.mallservice.payment_service.config.VnPayConfig;
import vn.tqd.mobilemall.mallservice.payment_service.dto.PaymentCacheData;
import vn.tqd.mobilemall.mallservice.payment_service.dto.request.PaymentProcessRequest;
import vn.tqd.mobilemall.mallservice.payment_service.dto.request.RefundRequest;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentProcessResponse;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentTransactionResponse;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.VnPayIpnResponse;
import vn.tqd.mobilemall.mallservice.payment_service.entity.PaymentTransaction;
import vn.tqd.mobilemall.mallservice.payment_service.mapper.PaymentMapper;
import vn.tqd.mobilemall.mallservice.payment_service.repository.PaymentTransactionRepository;
import vn.tqd.mobilemall.mallservice.payment_service.service.PaymentService;
import vn.tqd.mobilemall.mallservice.service.RedisService;
import vn.tqd.mobilemall.mallservice.utils.SecurityUtils;
import vn.tqd.mobilemall.mallservice.utils.UserCurrent;
// import vn.tqd.mobilemall.mallservice.utils.SecurityUtils; // Xóa import này hoặc không dùng trong callback
// import vn.tqd.mobilemall.mallservice.utils.UserCurrent;   // Không dùng UserCurrent trong callback

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final OrderRepository orderRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentMapper paymentMapper;
    private final NotificationClient notificationClient;
    private final ShipmentClient shipmentClient;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisService redisService;
    private static final String PAYMENT_CACHE_PREFIX = "PAYMENT_INFO:";
    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    // =================================================================================
    // 1. TẠO URL THANH TOÁN
    // =================================================================================
    @Override
    public PaymentProcessResponse processPayment(PaymentProcessRequest request, HttpServletRequest httpRequest) {
        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại"));

        if (order.getStatus() == OrderStatus.PAID) {
            throw new IllegalArgumentException("Đơn hàng này đã được thanh toán rồi!");
        }

        if (order.getPaymentMethod() == PaymentMethod.VNPAY) {
            String vnp_Version = "2.1.0";
            String vnp_Command = "pay";

            // SỬ DỤNG ORDER CODE CHO VN PAY (Dễ đối soát)
            // Format: ORD-xxxx_timestamp
            String vnp_TxnRef = order.getOrderCode() + "_" + System.currentTimeMillis();

            String vnp_IpAddr = VnPayConfig.getIpAddress(httpRequest);
            String vnp_TmnCode = VnPayConfig.vnp_TmnCode;

            long amount = order.getTotalAmount().multiply(new BigDecimal(100)).longValue();

            Map<String, String> vnp_Params = new HashMap<>();
            vnp_Params.put("vnp_Version", vnp_Version);
            vnp_Params.put("vnp_Command", vnp_Command);
            vnp_Params.put("vnp_TmnCode", vnp_TmnCode);
            vnp_Params.put("vnp_Amount", String.valueOf(amount));
            vnp_Params.put("vnp_CurrCode", "VND");

            if (request.getBankCode() != null && !request.getBankCode().isEmpty()) {
                vnp_Params.put("vnp_BankCode", request.getBankCode());
            } else {
                vnp_Params.put("vnp_BankCode", "NCB");
            }

            vnp_Params.put("vnp_TxnRef", vnp_TxnRef);
            vnp_Params.put("vnp_OrderInfo", "Thanh toan don hang:" + order.getOrderCode());
            vnp_Params.put("vnp_OrderType", "other");
            vnp_Params.put("vnp_Locale", "vn");
            vnp_Params.put("vnp_ReturnUrl", VnPayConfig.vnp_ReturnUrl);
            vnp_Params.put("vnp_IpAddr", vnp_IpAddr);

            Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
            SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");

            formatter.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));

            String vnp_CreateDate = formatter.format(cld.getTime());
            vnp_Params.put("vnp_CreateDate", vnp_CreateDate);

            cld.add(Calendar.MINUTE, 15);
            String vnp_ExpireDate = formatter.format(cld.getTime());
            vnp_Params.put("vnp_ExpireDate", vnp_ExpireDate);

            String queryUrl = hashAllFields(vnp_Params);
            String paymentUrl = VnPayConfig.vnp_PayUrl + "?" + queryUrl;
            UserCurrent currentUser = SecurityUtils.getCurrentUser(); // Lấy user hiện tại
            String email = (currentUser != null) ? currentUser.getEmail() : "";

            PaymentCacheData cacheData = PaymentCacheData.builder()
                    .orderId(order.getId())
                    .userId(order.getUserId())
                    .email(email)
                    .build();

            // Lưu vào Redis với Key là TxnRef (Mã giao dịch)
            // Set thời gian sống (TTL) là 30 phút (lâu hơn thời gian hết hạn thanh toán 15p của VNPay)
            redisTemplate.opsForValue().set(
                    PAYMENT_CACHE_PREFIX + vnp_TxnRef,
                    cacheData,
                    10,
                    TimeUnit.MINUTES
            );
            return PaymentProcessResponse.builder()
                    .paymentUrl(paymentUrl)
                    .message("Vui lòng thanh toán qua VNPay")
                    .build();
        }

        return null;
    }

    // =================================================================================
    // 2. XỬ LÝ RETURN URL (Frontend gọi)
    // =================================================================================
    @Override
    public PaymentTransactionResponse handleVnPayReturn(Map<String, String> queryParams) {
        log.info("---- VNPAY RETURN URL ----");

        String vnp_ResponseCode = queryParams.get("vnp_ResponseCode");
        String vnp_TxnRef = queryParams.get("vnp_TxnRef");

        // Fix lỗi parse Long nếu null
        long vnp_Amount = 0;
        if (queryParams.get("vnp_Amount") != null) {
            vnp_Amount = Long.parseLong(queryParams.get("vnp_Amount")) / 100;
        }

        if (!verifySignature(queryParams)) {
            return PaymentTransactionResponse.builder()
                    .status("FAILED")
                    .message("Chữ ký không hợp lệ")
                    .build();
        }
        String email = getEmailFromCache(vnp_TxnRef);

        // --- CẬP NHẬT LOGIC TÌM ORDER ---
        // vnp_TxnRef dạng: ORD-CODE-123_TIMESTAMP -> Cắt lấy OrderCode
        String orderCode = vnp_TxnRef.split("_")[0];

        // Tìm bằng findByOrderCode (Giả sử bạn đã thêm hàm này vào Repo)
        Order order = orderRepository.findByOrderCode(orderCode).orElse(null);

        // Handle trường hợp không tìm thấy Order
        if (order == null) {
            return PaymentTransactionResponse.builder()
                    .status("FAILED")
                    .message("Không tìm thấy đơn hàng: " + orderCode)
                    .build();
        }

        String orderId = order.getId(); // Lấy ID UUID từ order tìm được

        if ("00".equals(vnp_ResponseCode)) {
            // [QUAN TRỌNG] Logic update trạng thái đơn hàng khi Return URL
            // (Chỉ dùng cho môi trường Test/Dev nếu IPN chưa thông. Prod nên dựa vào IPN)

            if (order != null) {
                // Check số tiền
                long orderAmount = order.getTotalAmount().longValue();
                if (orderAmount != vnp_Amount) {
                    log.warn("Cảnh báo: Số tiền không khớp! Order={} VNPAY={}", orderAmount, vnp_Amount);
                }

                if(order.getStatus() != OrderStatus.PAID) {
                    order.setStatus(OrderStatus.PAID);
                    Order savedOrder = orderRepository.save(order);
                    for (OrderItem item : order.getOrderItems()) {
                        // Cộng số lượng item này vào Redis
                        redisService.incrementSoldQuantity(item.getSkuId(), item.getQuantity());
                    }
                    // --- SỬA LỖI CLASS CAST EXCEPTION Ở ĐÂY ---
                    // Không gọi SecurityUtils.getCurrentUser() vì request redirect thường mất session/token

                    try {
                        NotificationRequest notiRequest = NotificationRequest.builder()
                                .userId(savedOrder.getUserId()) // Lấy ID từ Order
                                .email(email) // Tạm để rỗng vì Order chưa lưu email. (Hoặc cần gọi UserClient để fetch)
                                .title("Thanh toán thành công")
                                .content("Đơn hàng " + savedOrder.getOrderCode() + " đã thanh toán thành công.")
                                .type("ORDER_SUCCESS")
                                .build();
                        notificationClient.sendNotification(notiRequest);
                    } catch (Exception e) {
                        log.error("Lỗi gửi thông báo (Return): {}", e.getMessage());
                    }

                    try {
                        ShipmentRequest shipRequest = ShipmentRequest.builder()
                                .orderId(savedOrder.getId())
                                .userId(savedOrder.getUserId())
                                .codAmount(savedOrder.getFinalAmount())
                                .receiverInfo(savedOrder.getReceiverInfo())
                                .note(savedOrder.getNote())
                                .build();
                        shipmentClient.createShipment(shipRequest);
                    } catch (Exception e) {
                        log.error("Lỗi tạo vận đơn (Return): {}", e.getMessage());
                    }
                }
            }

            return PaymentTransactionResponse.builder()
                    .status("SUCCESS")
                    .message("Giao dịch thành công")
                    .orderId(orderId)
                    .amount(new BigDecimal(vnp_Amount))
                    .transactionNo(queryParams.get("vnp_TransactionNo"))
                    .build();
        } else {
            return PaymentTransactionResponse.builder()
                    .status("FAILED")
                    .message("Giao dịch thất bại: " + vnp_ResponseCode)
                    .orderId(orderId)
                    .build();
        }
    }

    // =================================================================================
    // 3. XỬ LÝ IPN (Server-to-Server)
    // =================================================================================
    @Override
    @Transactional
    public VnPayIpnResponse handleVnPayIpn(Map<String, String> queryParams) {
        log.info("---- VNPAY IPN CALLBACK ----");

        try {
            if (!verifySignature(queryParams)) {
                return new VnPayIpnResponse("97", "Invalid Checksum");
            }

            String vnp_ResponseCode = queryParams.get("vnp_ResponseCode");
            String vnp_TxnRef = queryParams.get("vnp_TxnRef");

            // --- CẬP NHẬT LOGIC TÌM ORDER ---
            String orderCode = vnp_TxnRef.split("_")[0];
            long vnp_Amount = Long.parseLong(queryParams.get("vnp_Amount")) / 100;

            Order order = orderRepository.findByOrderCode(orderCode).orElse(null);
            if (order == null) {
                return new VnPayIpnResponse("01", "Order not found");
            }

            long orderAmount = order.getTotalAmount().longValue();
            if (orderAmount != vnp_Amount) {
                return new VnPayIpnResponse("04", "Invalid Amount");
            }

            if (order.getStatus() == OrderStatus.PAID) {
                return new VnPayIpnResponse("02", "Order already confirmed");
            }
            String email = getEmailFromCache(vnp_TxnRef);
            if ("00".equals(vnp_ResponseCode)) {
                order.setStatus(OrderStatus.PAID);
                Order savedOrder = orderRepository.save(order);

                // --- SỬA LỖI CLASS CAST EXCEPTION Ở ĐÂY ---
                // Xóa SecurityUtils.getCurrentUser()

                try {
                    NotificationRequest notiRequest = NotificationRequest.builder()
                            .userId(savedOrder.getUserId())
                            .email(email)
                            .title("Đặt hàng thành công")
                            .content("Đơn hàng " + savedOrder.getOrderCode() + " đã được thanh toán.")
                            .type("ORDER_SUCCESS")
                            .build();
                    notificationClient.sendNotification(notiRequest);
                } catch (Exception e) {
                    log.error("Lỗi gửi thông báo (IPN): {}", e.getMessage());
                }

                try {
                    ShipmentRequest shipRequest = ShipmentRequest.builder()
                            .orderId(savedOrder.getId())
                            .codAmount(savedOrder.getFinalAmount())
                            .receiverInfo(savedOrder.getReceiverInfo())
                            .note(savedOrder.getNote())
                            .build();
                    shipmentClient.createShipment(shipRequest);
                } catch (Exception e) {
                    log.error("Lỗi tạo vận đơn (IPN): {}", e.getMessage());
                }

                savePaymentTransaction(order, queryParams, "SUCCESS");
                return new VnPayIpnResponse("00", "Confirm Success");
            } else {
                log.info("Thanh toán thất bại đơn hàng: {}", orderCode);
                savePaymentTransaction(order, queryParams, "FAILED");
                return new VnPayIpnResponse("00", "Confirm Success");
            }

        } catch (Exception e) {
            log.error("Lỗi xử lý IPN", e);
            return new VnPayIpnResponse("99", "Unknown Error");
        }
    }

    @Override
    public String getVnPayRedirectUrl(Map<String, String> queryParams) {
        // 1. Gọi hàm xử lý nghiệp vụ (Update DB, gửi mail...) mà bạn đã viết
        PaymentTransactionResponse result = this.handleVnPayReturn(queryParams);

        // 2. Logic quyết định URL nằm gọn trong Service
        StringBuilder url = new StringBuilder(frontendUrl);

        if ("SUCCESS".equals(result.getStatus())) {
            // Về trang thành công
            url.append("/payment/success")
                    .append("?amount=").append(result.getAmount());
        } else {
            // Về trang thất bại (Fix lỗi URL string connection)
            url.append("/payment/failed")
                    .append("?message=").append(URLEncoder.encode(result.getMessage(), StandardCharsets.UTF_8));
        }

        return url.toString();
    }

    @Override
    public Page<PaymentTransactionResponse> getAllTransactions(String status, String keyword, Pageable pageable) {
        // Nếu keyword rỗng thì set null để query JPQL bỏ qua điều kiện đó
        if (keyword != null && keyword.trim().isEmpty()) {
            keyword = null;
        }

        return paymentTransactionRepository.findAllByFilter(status, keyword, pageable)
                .map(paymentMapper::toResponse);
    }

    @Override
    public void syncTransactionStatus(String orderId, HttpServletRequest request) {
        throw new UnsupportedOperationException("Chức năng đang phát triển");
    }

    @Override
    public void refundPayment(RefundRequest request, HttpServletRequest httpServletRequest) {
        throw new UnsupportedOperationException("Chức năng đang phát triển");
    }

    @Override
    public PaymentTransactionResponse getTransactionByOrderId(String orderId) {
        PaymentTransaction trans = paymentTransactionRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Giao dịch không tồn tại"));
        return paymentMapper.toResponse(trans);
    }

    private String hashAllFields(Map<String, String> fields) {
        List<String> fieldNames = new ArrayList<>(fields.keySet());
        Collections.sort(fieldNames);
        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        Iterator<String> itr = fieldNames.iterator();
        while (itr.hasNext()) {
            String fieldName = itr.next();
            String fieldValue = fields.get(fieldName);
            if ((fieldValue != null) && (fieldValue.length() > 0)) {
                // Build hash data
                hashData.append(fieldName);
                hashData.append('=');
                hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                // Build query
                query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII));
                query.append('=');
                query.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                if (itr.hasNext()) {
                    query.append('&');
                    hashData.append('&');
                }
            }
        }
        String queryUrl = query.toString();
        String vnp_SecureHash = VnPayConfig.hmacSHA512(VnPayConfig.vnp_HashSecret, hashData.toString());
        queryUrl += "&vnp_SecureHash=" + vnp_SecureHash;
        return queryUrl;
    }

    private boolean verifySignature(Map<String, String> queryParams) {
        String vnp_SecureHash = queryParams.get("vnp_SecureHash");
        if (vnp_SecureHash == null) return false;

        Map<String, String> fields = new HashMap<>(queryParams);
        fields.remove("vnp_SecureHashType");
        fields.remove("vnp_SecureHash");

        List<String> fieldNames = new ArrayList<>(fields.keySet());
        Collections.sort(fieldNames);
        StringBuilder hashData = new StringBuilder();
        Iterator<String> itr = fieldNames.iterator();
        while (itr.hasNext()) {
            String fieldName = itr.next();
            String fieldValue = fields.get(fieldName);
            if ((fieldValue != null) && (fieldValue.length() > 0)) {
                hashData.append(fieldName);
                hashData.append('=');
                hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                if (itr.hasNext()) {
                    hashData.append('&');
                }
            }
        }
        String signValue = VnPayConfig.hmacSHA512(VnPayConfig.vnp_HashSecret, hashData.toString());
        return signValue.equals(vnp_SecureHash);
    }

    private void savePaymentTransaction(Order order, Map<String, String> params, String status) {
        PaymentTransaction trans = PaymentTransaction.builder()
                .orderId(order.getId()) // Vẫn lưu UUID vào bảng Transaction để join bảng dễ dàng
                .amount(order.getTotalAmount())
                .paymentMethod(PaymentMethod.VNPAY)
                .status(status)
                .referenceNumber(params.get("vnp_TxnRef")) // Lưu cái chuỗi ORD-xxx_timestamp vào đây
                .transactionNo(params.get("vnp_TransactionNo"))
                .bankCode(params.get("vnp_BankCode"))
                .cardType(params.get("vnp_CardType"))
                .message(status.equals("SUCCESS") ? "Thanh toán thành công" : "Thanh toán thất bại")
                .build();
        paymentTransactionRepository.save(trans);
    }
    // Viết 1 hàm private để tái sử dụng
    private String getEmailFromCache(String vnp_TxnRef) {
        try {
            Object cachedObject = redisTemplate.opsForValue().get(PAYMENT_CACHE_PREFIX + vnp_TxnRef);
            if (cachedObject instanceof PaymentCacheData) {
                return ((PaymentCacheData) cachedObject).getEmail();
            } else if (cachedObject instanceof LinkedHashMap) {
                // Đề phòng trường hợp Jackson deserialize ra Map như lỗi cũ
                return (String) ((LinkedHashMap<?, ?>) cachedObject).get("email");
            }
        } catch (Exception e) {
            log.error("Lỗi lấy cache Redis: {}", e.getMessage());
        }
        return ""; // Trả về rỗng nếu không tìm thấy
    }
}
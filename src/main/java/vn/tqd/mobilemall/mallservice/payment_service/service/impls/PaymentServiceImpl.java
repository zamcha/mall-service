package vn.tqd.mobilemall.mallservice.payment_service.service.impls;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.order_service.entity.Order;


import vn.tqd.mobilemall.mallservice.order_service.entity.enums.OrderStatus;
import vn.tqd.mobilemall.mallservice.order_service.entity.enums.PaymentMethod;
import vn.tqd.mobilemall.mallservice.order_service.repository.OrderRepository;
import vn.tqd.mobilemall.mallservice.payment_service.config.VnPayConfig;
import vn.tqd.mobilemall.mallservice.payment_service.dto.request.PaymentProcessRequest;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentProcessResponse;
import vn.tqd.mobilemall.mallservice.payment_service.dto.response.PaymentTransactionResponse;
import vn.tqd.mobilemall.mallservice.payment_service.entity.PaymentTransaction;
import vn.tqd.mobilemall.mallservice.payment_service.mapper.PaymentMapper;
import vn.tqd.mobilemall.mallservice.payment_service.repository.PaymentTransactionRepository;
import vn.tqd.mobilemall.mallservice.payment_service.service.PaymentService;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final OrderRepository orderRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentMapper paymentMapper;

    @Override
    public PaymentProcessResponse processPayment(PaymentProcessRequest request, HttpServletRequest httpRequest) {
        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại"));

        if (order.getStatus() == OrderStatus.PAID) {
            throw new IllegalArgumentException("Đơn hàng đã thanh toán");
        }

        if (order.getPaymentMethod() == PaymentMethod.VNPAY) {
            // --- LOGIC TẠO URL VNPAY ---
            String vnp_TxnRef = VnPayConfig.getRandomNumber(8);
            String vnp_IpAddr = VnPayConfig.getIpAddress(httpRequest);
            long amount = order.getTotalAmount().multiply(new BigDecimal(100)).longValue();

            Map<String, String> vnp_Params = new HashMap<>();
            vnp_Params.put("vnp_Version", "2.1.0");
            vnp_Params.put("vnp_Command", "pay");
            vnp_Params.put("vnp_TmnCode", VnPayConfig.vnp_TmnCode);
            vnp_Params.put("vnp_Amount", String.valueOf(amount));
            vnp_Params.put("vnp_CurrCode", "VND");
            vnp_Params.put("vnp_BankCode", "NCB"); // Demo Sandbox
            vnp_Params.put("vnp_TxnRef", vnp_TxnRef);
            vnp_Params.put("vnp_OrderInfo", "Thanh toan don:" + order.getId());
            vnp_Params.put("vnp_OrderType", "other");
            vnp_Params.put("vnp_Locale", "vn");
            vnp_Params.put("vnp_ReturnUrl", VnPayConfig.vnp_ReturnUrl);
            vnp_Params.put("vnp_IpAddr", vnp_IpAddr);

            Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
            SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
            vnp_Params.put("vnp_CreateDate", formatter.format(cld.getTime()));
            cld.add(Calendar.MINUTE, 15);
            vnp_Params.put("vnp_ExpireDate", formatter.format(cld.getTime()));

            // Build Query URL & Hash
            List<String> fieldNames = new ArrayList<>(vnp_Params.keySet());
            Collections.sort(fieldNames);
            StringBuilder hashData = new StringBuilder();
            StringBuilder query = new StringBuilder();
            Iterator<String> itr = fieldNames.iterator();
            while (itr.hasNext()) {
                String fieldName = itr.next();
                String fieldValue = vnp_Params.get(fieldName);
                if ((fieldValue != null) && (fieldValue.length() > 0)) {
                    // Build hash data
                    hashData.append(fieldName);
                    hashData.append('=');
                    hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.UTF_8));
                    // Build query
                    query.append(URLEncoder.encode(fieldName, StandardCharsets.UTF_8));
                    query.append('=');
                    query.append(URLEncoder.encode(fieldValue, StandardCharsets.UTF_8));
                    if (itr.hasNext()) {
                        query.append('&');
                        hashData.append('&');
                    }
                }
            }

            String queryUrl = query.toString();
            String vnp_SecureHash = VnPayConfig.hmacSHA512(VnPayConfig.vnp_HashSecret, hashData.toString());
            queryUrl += "&vnp_SecureHash=" + vnp_SecureHash;

            return PaymentProcessResponse.builder()
                    .paymentUrl(VnPayConfig.vnp_PayUrl + "?" + queryUrl)
                    .message("Vui lòng thanh toán")
                    .build();
        }
        return null;
    }

    @Override
    @Transactional
    public PaymentTransactionResponse handleVnPayCallback(Map<String, String> queryParams) {
        log.info("---- BẮT ĐẦU XỬ LÝ CALLBACK VNPAY ----");

        // 1. Log param để kiểm tra (Spring đã tự decode URL, ví dụ %20 thành dấu cách)
        log.info("VNPAY Params: {}", queryParams);

        try {
            // 2. Lấy Secure Hash từ params gửi về
            String vnp_SecureHash = queryParams.get("vnp_SecureHash");

            // 3. Clone mốt bản sao để tính checksum (tránh sửa map gốc)
            Map<String, String> fields = new HashMap<>(queryParams);
            if (fields.containsKey("vnp_SecureHashType")) fields.remove("vnp_SecureHashType");
            if (fields.containsKey("vnp_SecureHash")) fields.remove("vnp_SecureHash");

            // 4. Sort và Hash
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
                    // Vì Spring đã decode rồi, nên khi hash ta phải encode lại để khớp với thuật toán VNPAY
                    hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                    if (itr.hasNext()) {
                        hashData.append('&');
                    }
                }
            }
            String signValue = VnPayConfig.hmacSHA512(VnPayConfig.vnp_HashSecret, hashData.toString());
            log.info("Server Hash: {} | VNPAY Hash: {}", signValue, vnp_SecureHash);

            if (!signValue.equals(vnp_SecureHash)) {
                log.error("Chữ ký không hợp lệ!");
                return PaymentTransactionResponse.builder().status("FAILED").message("Invalid Signature").build();
            }

            // 5. Check Status
            if ("00".equals(queryParams.get("vnp_ResponseCode"))) {

                String orderInfo = queryParams.get("vnp_OrderInfo");
                log.info("Order Info: {}", orderInfo);

                // Parse ID
                String orderId = null;
                if(orderInfo != null && orderInfo.length() >= 36) {
                    orderId = orderInfo.substring(orderInfo.length() - 36);
                }

                // Update DB
                Order order = orderRepository.findById(orderId)
                        .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

                if(order.getStatus() != OrderStatus.PAID) {
                    order.setStatus(OrderStatus.PAID);
                    orderRepository.save(order);
                }

                PaymentTransaction trans = PaymentTransaction.builder()
                        .orderId(orderId)
                        .amount(order.getTotalAmount())
                        .paymentMethod(PaymentMethod.VNPAY)
                        .status("SUCCESS")
                        .referenceNumber(queryParams.get("vnp_TxnRef"))
                        .transactionNo(queryParams.get("vnp_TransactionNo"))
                        .bankCode(queryParams.get("vnp_BankCode"))
                        .cardType(queryParams.get("vnp_CardType"))
                        .message("Thanh toán thành công")
                        .build();

                PaymentTransaction savedTrans = paymentTransactionRepository.save(trans);

                return paymentMapper.toResponse(savedTrans);
            } else {
                return PaymentTransactionResponse.builder().status("FAILED").message("VNPAY Error").build();
            }

        } catch (Exception e) {
            log.error("LỖI XỬ LÝ: ", e);
            throw new RuntimeException(e.getMessage());
        }
    }
    @Override
    public PaymentTransactionResponse getTransactionByOrderId(String orderId) {
        PaymentTransaction trans = paymentTransactionRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Not found"));
        return paymentMapper.toResponse(trans);
    }
}
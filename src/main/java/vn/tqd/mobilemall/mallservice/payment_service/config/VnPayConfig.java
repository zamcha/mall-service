package vn.tqd.mobilemall.mallservice.payment_service.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.*;
@Component
public class VnPayConfig {
    // 1. Cấu hình Sandbox (Dùng chung cho Dev)
    public static String vnp_PayUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    public static String vnp_ReturnUrl; //= "http://localhost:8888/mall-service/api/v1/payment/vnpay-return"; // URL nhận kết quả
    public static String vnp_TmnCode = "5UFB14VQ"; // Mã website test
    public static String vnp_HashSecret = "9Y8OHNV7J0NSTVHMHQ4AW5HRDQ5O6MW9"; // Secret Key test
    public static String vnp_ApiUrl = "https://sandbox.vnpayment.vn/merchant_webapi/api/transaction";
    @Value("${vnp.return-url}")
    public void setVnp_ReturnUrl(String returnUrl) {
        VnPayConfig.vnp_ReturnUrl = returnUrl;
    }

    // Hàm mã hóa dữ liệu (Checksum)
    public static String hmacSHA512(final String key, final String data) {
        try {
            if (key == null || data == null) return "";
            final Mac hmac512 = Mac.getInstance("HmacSHA512");
            byte[] hmacKeyBytes = key.getBytes();
            final SecretKeySpec secretKey = new SecretKeySpec(hmacKeyBytes, "HmacSHA512");
            hmac512.init(secretKey);
            byte[] dataBytes = data.getBytes(StandardCharsets.UTF_8);
            byte[] result = hmac512.doFinal(dataBytes);
            StringBuilder sb = new StringBuilder(2 * result.length);
            for (byte b : result) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception ex) {
            return "";
        }
    }

    // Hàm lấy IP người dùng
    public static String getIpAddress(HttpServletRequest request) {
        String ipAdress;
        try {
            ipAdress = request.getHeader("X-FORWARDED-FOR");
            if (ipAdress == null) {
                ipAdress = request.getRemoteAddr();
            }
        } catch (Exception e) {
            ipAdress = "Invalid IP:" + e.getMessage();
        }
        return "127.0.0.1"; // Dev local thì fix cứng cũng được, lên Prod thì mở comment trên
    }

    // Hàm random mã giao dịch
    public static String getRandomNumber(int len) {
        Random rnd = new Random();
        String chars = "0123456789";
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
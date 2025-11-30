package vn.tqd.mobilemall.mallservice.utils;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

public class SecurityUtils {

    public static Integer getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            // 1. Lấy ra dưới dạng Object chung chung
            Object uidObj = jwt.getClaims().get("uid");


            if (uidObj instanceof Number) {

                return ((Number) uidObj).intValue();
            }
        }
        throw new RuntimeException("User chưa đăng nhập hoặc Token không hợp lệ (thiếu uid)");
    }

    public static String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication.getName();
    }
}
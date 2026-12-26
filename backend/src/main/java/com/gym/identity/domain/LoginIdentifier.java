package com.gym.identity.domain;

import java.util.Locale;

/** Dạng chuẩn của email và SĐT. Nơi lưu và nơi tra cứu phải dùng chung. */
public final class LoginIdentifier {

    private LoginIdentifier() {
    }

    public static boolean isEmail(String identifier) {
        return identifier.contains("@");
    }

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** {@code +84 912-345.678} thành {@code 0912345678}. */
    public static String normalizePhone(String phone) {
        String compact = phone.replaceAll("[\\s.-]", "");
        return compact.startsWith("+84") ? "0" + compact.substring(3) : compact;
    }

    public static String normalize(String identifier) {
        return isEmail(identifier) ? normalizeEmail(identifier) : normalizePhone(identifier);
    }
}

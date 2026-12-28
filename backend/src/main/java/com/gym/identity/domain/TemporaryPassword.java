package com.gym.identity.domain;

import java.security.SecureRandom;
import java.util.stream.Collectors;

/** Mật khẩu tạm gửi qua email, phải đổi ở lần đăng nhập đầu. */
public final class TemporaryPassword {

    /** Bỏ các ký tự dễ nhầm khi gõ lại: 0, O, 1, l, I. */
    private static final String ALPHABET = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LENGTH = 12;
    private static final SecureRandom RANDOM = new SecureRandom();

    private TemporaryPassword() {
    }

    public static String generate() {
        return RANDOM.ints(LENGTH, 0, ALPHABET.length())
                .mapToObj(i -> String.valueOf(ALPHABET.charAt(i)))
                .collect(Collectors.joining());
    }
}

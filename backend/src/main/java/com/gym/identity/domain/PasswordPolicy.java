package com.gym.identity.domain;

import java.nio.charset.StandardCharsets;

public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;

    /** BCrypt bỏ qua phần sau byte thứ 72: hai mật khẩu chỉ khác nhau ở phần đó sẽ bị coi là một. */
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    public static boolean isAcceptable(String password) {
        return password.codePointCount(0, password.length()) >= MIN_LENGTH && fitsHash(password);
    }

    public static boolean fitsHash(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}

package com.gym.identity.application;

import com.gym.identity.domain.PasswordPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class PasswordHasher {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String unmatchable = encoder.encode("không ai có mật khẩu này");

    String hash(String password) {
        return encoder.encode(password);
    }

    /** {@code hash} là {@code null}: vẫn tính một lần băm, để thời gian trả lời không lộ tài khoản có tồn tại hay không. */
    boolean matches(String password, String hash) {
        if (!PasswordPolicy.fitsHash(password)) {
            return false;
        }
        return encoder.matches(password, hash == null ? unmatchable : hash) && hash != null;
    }
}

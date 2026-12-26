package com.gym.identity.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gym.identity.application.Account;
import java.util.List;

/**
 * Schema {@code Me}. {@code member} và {@code trainer} thuộc module khác nên chưa có (T1-01, T1-04); {@code avatarUrl}
 * có khi làm ảnh đại diện (T2-12).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
record MeResponse(
        long userId,
        String role,
        List<String> permissions,
        String fullName,
        String email,
        String phone,
        boolean mustChangePassword) {

    static MeResponse of(Account account) {
        return new MeResponse(
                account.userId(),
                account.role(),
                account.permissions(),
                account.fullName(),
                account.email(),
                account.phone(),
                account.mustChangePassword());
    }
}

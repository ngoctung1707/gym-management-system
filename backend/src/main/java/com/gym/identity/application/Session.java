package com.gym.identity.application;

import com.gym.identity.domain.RefreshToken;
import java.time.Duration;
import java.time.Instant;

/** Phiên vừa cấp. {@link #toString} không in token. */
public record Session(String accessToken, Instant accessTokenExpiresAt, String refreshToken, Account account) {

    public static final Duration REFRESH_TOKEN_LIFETIME = RefreshToken.LIFETIME;

    @Override
    public String toString() {
        return "Session[userId=" + account.userId() + "]";
    }
}

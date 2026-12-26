package com.gym.identity.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gym.identity.application.Session;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Schema {@code AuthSession}. {@code refreshToken} chỉ có khi nơi nhận là mobile. */
@JsonInclude(JsonInclude.Include.NON_NULL)
record AuthSessionResponse(
        String accessToken, OffsetDateTime accessTokenExpiresAt, String refreshToken, MeResponse user) {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    static AuthSessionResponse withRefreshToken(Session session) {
        return of(session, session.refreshToken());
    }

    static AuthSessionResponse withoutRefreshToken(Session session) {
        return of(session, null);
    }

    private static AuthSessionResponse of(Session session, String refreshToken) {
        return new AuthSessionResponse(
                session.accessToken(),
                session.accessTokenExpiresAt().atZone(VIETNAM).toOffsetDateTime(),
                refreshToken,
                MeResponse.of(session.account()));
    }

    @Override
    public String toString() {
        return "AuthSessionResponse[]";
    }
}

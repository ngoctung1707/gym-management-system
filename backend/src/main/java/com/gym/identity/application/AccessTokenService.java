package com.gym.identity.application;

import com.gym.config.RealTime;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

/** JWT ký HS256, chỉ chứa id người dùng và id chuỗi phiên. Quyền và trạng thái luôn đọc lại từ CSDL. */
@Service
class AccessTokenService {

    static final Duration LIFETIME = Duration.ofMinutes(15);

    private static final String SESSION_ID = "sid";
    private static final int MIN_SECRET_BYTES = 32;

    private final RealTime realTime;
    private final JwtEncoder encoder;
    private final NimbusJwtDecoder decoder;

    AccessTokenService(@Value("${gym.security.jwt-secret}") String secret, RealTime realTime) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET trong .env phải có ít nhất " + MIN_SECRET_BYTES
                    + " byte. Tạo bằng lệnh: openssl rand -base64 48");
        }
        SecretKey key = new SecretKeySpec(bytes, "HmacSHA256");
        this.realTime = realTime;
        this.encoder = NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
        this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        // Bộ kiểm tra mặc định tự đọc đồng hồ của máy và cho lệch 60 giây.
        this.decoder.setJwtValidator(this::validateExpiry);
    }

    AccessToken issue(long userId, UUID sessionId) {
        Instant now = realTime.now();
        Instant expiresAt = now.plus(LIFETIME);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(Long.toString(userId))
                .claim(SESSION_ID, sessionId.toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        String value = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new AccessToken(value, expiresAt);
    }

    /** Trống nếu token hỏng, sai chữ ký hoặc hết hạn. */
    Optional<Claims> parse(String token) {
        try {
            Jwt jwt = decoder.decode(token);
            return Optional.of(new Claims(
                    Long.parseLong(jwt.getSubject()), UUID.fromString(jwt.getClaimAsString(SESSION_ID))));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private OAuth2TokenValidatorResult validateExpiry(Jwt jwt) {
        return jwt.getExpiresAt() != null && jwt.getExpiresAt().isAfter(realTime.now())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
    }

    record AccessToken(String value, Instant expiresAt) {
    }

    record Claims(long userId, UUID sessionId) {
    }
}

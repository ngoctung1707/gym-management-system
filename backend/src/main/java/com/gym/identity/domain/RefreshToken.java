package com.gym.identity.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Một mắt xích của chuỗi phiên ({@code familyId}) trên một thiết bị. Chỉ giữ bản băm của token.
 *
 * <p>Mọi mốc thời gian ở đây, kể cả {@code createdAt}, theo giờ thật để tua giờ demo không làm hỏng phiên.
 */
@Entity
public class RefreshToken {

    public static final Duration LIFETIME = Duration.ofDays(30);

    /** Token vừa xoay vòng còn dùng được thêm chừng này, cho hai yêu cầu làm mới gửi gần như cùng lúc. */
    public static final Duration REUSE_GRACE = Duration.ofSeconds(10);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String tokenHash;
    private UUID familyId;
    private String deviceName;
    private Instant expiresAt;
    private Instant revokedAt;
    private Instant createdAt;

    protected RefreshToken() {
    }

    public RefreshToken(Long userId, String tokenHash, UUID familyId, String deviceName, Instant now) {
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.familyId = familyId;
        this.deviceName = deviceName;
        this.createdAt = now;
        this.expiresAt = now.plus(LIFETIME);
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }

    /** Chỉ là điều kiện của riêng token này; chuỗi phiên còn phải có token hiệu lực. */
    public boolean isWithinReuseGrace(Instant now) {
        return isRevoked() && !isExpired(now) && !now.isAfter(revokedAt.plus(REUSE_GRACE));
    }

    public void rotate(Instant now) {
        revokedAt = now;
    }

    public UUID familyId() {
        return familyId;
    }

    public String deviceName() {
        return deviceName;
    }
}

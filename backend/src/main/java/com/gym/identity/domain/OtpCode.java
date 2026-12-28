package com.gym.identity.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Duration;
import java.time.Instant;

/**
 * Mã xác thực gửi qua email, chỉ giữ bản băm. Mỗi email và mục đích chỉ mã mới nhất có giá trị.
 *
 * <p>Mọi mốc thời gian, kể cả {@code createdAt}, theo giờ thật để tua giờ demo không làm hỏng mã.
 */
@Entity
public class OtpCode {

    public static final Duration LIFETIME = Duration.ofMinutes(5);
    public static final Duration RESEND_INTERVAL = Duration.ofSeconds(60);
    public static final int MAX_FAILURES = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;

    @Enumerated(EnumType.STRING)
    private OtpPurpose purpose;

    private String codeHash;

    /** Số lần nhập sai. */
    private short attempts;

    private Instant expiresAt;

    /** Lúc mã được dùng, bị hủy hoặc bị mã mới thay. */
    private Instant consumedAt;

    private Instant createdAt;

    protected OtpCode() {
    }

    public OtpCode(String email, OtpPurpose purpose, String codeHash, Instant now) {
        this.email = email;
        this.purpose = purpose;
        this.codeHash = codeHash;
        this.createdAt = now;
        this.expiresAt = now.plus(LIFETIME);
    }

    public boolean isConsumed() {
        return consumedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }

    public boolean isBlocked() {
        return attempts >= MAX_FAILURES;
    }

    /** Mã đã bị hủy, ví dụ vì không gửi được email, thì không phải chờ. */
    public boolean mustWaitToResend(Instant now) {
        return !isConsumed() && resendAfter().isAfter(now);
    }

    public Instant resendAfter() {
        return createdAt.plus(RESEND_INTERVAL);
    }

    public void recordFailure() {
        attempts++;
    }

    public void consume(Instant now) {
        consumedAt = now;
    }

    public Long id() {
        return id;
    }

    public String codeHash() {
        return codeHash;
    }

    public Instant expiresAt() {
        return expiresAt;
    }
}

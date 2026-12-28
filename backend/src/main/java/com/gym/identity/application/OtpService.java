package com.gym.identity.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.RealTime;
import com.gym.identity.domain.OtpCode;
import com.gym.identity.domain.OtpCodeRepository;
import com.gym.identity.domain.OtpPurpose;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phát và kiểm tra mã xác thực, theo giờ thật. Khi tài khoản đã có, nơi gọi phải khóa dòng tài khoản trước, để các yêu
 * cầu cùng một email chạy lần lượt và không vượt được giới hạn.
 */
@Component
class OtpService {

    static final int MAX_PER_DAY = 10;
    private static final Duration DAY = Duration.ofHours(24);

    private final SecureRandom random = new SecureRandom();
    private final OtpCodeRepository codes;
    private final PasswordHasher hasher;
    private final RealTime realTime;

    OtpService(OtpCodeRepository codes, PasswordHasher hasher, RealTime realTime) {
        this.codes = codes;
        this.hasher = hasher;
        this.realTime = realTime;
    }

    /** Mọi mã cũ của email này hết giá trị. Mã không gửi được cũng tính vào giới hạn trong ngày. */
    @Transactional(propagation = Propagation.MANDATORY)
    IssuedOtp issue(String email, OtpPurpose purpose) {
        Instant now = realTime.now();
        boolean tooSoon = codes.findFirstByEmailAndPurposeOrderByIdDesc(email, purpose)
                .filter(latest -> latest.mustWaitToResend(now))
                .isPresent();
        if (tooSoon || codes.countSince(email, now.minus(DAY)) >= MAX_PER_DAY) {
            throw new BusinessException(ErrorCode.RATE_LIMITED);
        }
        codes.cancelAll(email, purpose, now);
        String code = "%06d".formatted(random.nextInt(1_000_000));
        // BCrypt chứ không SHA-256: chỉ có một triệu khả năng, băm nhanh thì dò ra ngay khi lộ CSDL.
        OtpCode saved = codes.save(new OtpCode(email, purpose, hasher.hash(code), now));
        return new IssuedOtp(saved.id(), code, new OtpTicket(email, saved.expiresAt(), saved.resendAfter()));
    }

    /** Hạn của một mã phát lúc này, trả cho email không có gì để gửi. */
    OtpTicket emptyTicket(String email) {
        Instant now = realTime.now();
        return new OtpTicket(email, now.plus(OtpCode.LIFETIME), now.plus(OtpCode.RESEND_INTERVAL));
    }

    /** Trả kết quả chứ không ném lỗi, để số lần sai vẫn được lưu. */
    @Transactional(propagation = Propagation.MANDATORY)
    OtpCheck check(String email, OtpPurpose purpose, String code) {
        Instant now = realTime.now();
        OtpCode latest = codes.findFirstByEmailAndPurposeOrderByIdDesc(email, purpose).orElse(null);
        if (latest == null || latest.isConsumed()) {
            return OtpCheck.INVALID;
        }
        if (latest.isBlocked()) {
            return OtpCheck.BLOCKED;
        }
        if (latest.isExpired(now)) {
            return OtpCheck.EXPIRED;
        }
        if (!hasher.matches(code, latest.codeHash())) {
            latest.recordFailure();
            return OtpCheck.INVALID;
        }
        latest.consume(now);
        return OtpCheck.ACCEPTED;
    }

    /** Email không gửi được: hủy mã để người dùng thử lại ngay. */
    @Transactional
    public void cancel(long otpId) {
        codes.cancel(otpId, realTime.now());
    }

    enum OtpCheck {
        ACCEPTED,
        INVALID,
        EXPIRED,
        BLOCKED
    }

    /** {@link #toString} không in mã. */
    record IssuedOtp(long id, String code, OtpTicket ticket) {

        @Override
        public String toString() {
            return "IssuedOtp[id=" + id + "]";
        }
    }
}

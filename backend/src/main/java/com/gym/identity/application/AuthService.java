package com.gym.identity.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.identity.CurrentUser;
import com.gym.identity.domain.LoginIdentifier;
import com.gym.identity.domain.User;
import com.gym.identity.domain.UserRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final SessionService sessions;
    private final AccountReader accounts;
    private final PasswordHasher passwords;
    private final LoginLimiter limiter;
    private final Clock clock;

    AuthService(
            UserRepository users,
            SessionService sessions,
            AccountReader accounts,
            PasswordHasher passwords,
            LoginLimiter limiter,
            Clock clock) {
        this.users = users;
        this.sessions = sessions;
        this.accounts = accounts;
        this.passwords = passwords;
        this.limiter = limiter;
        this.clock = clock;
    }

    /** Trạng thái tài khoản chỉ được báo khi mật khẩu đúng, để không lộ tài khoản nào tồn tại. */
    @Transactional
    public Session login(String identifier, String password, String deviceName) {
        String normalized = LoginIdentifier.normalize(identifier);
        Long userId = users.findIdByEmailOrPhone(normalized).orElse(null);
        if (!limiter.tryAcquire(userId, normalized)) {
            throw new BusinessException(ErrorCode.RATE_LIMITED);
        }
        User user = userId == null ? null : users.lockById(userId).orElse(null);
        String hash = user != null && user.hasUsablePassword() ? user.passwordHash() : null;
        if (!passwords.matches(password, hash)) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (!user.canLogin()) {
            limiter.release(userId);
            throw new BusinessException(switch (user.status()) {
                case LOCKED -> ErrorCode.ACCOUNT_LOCKED;
                case PENDING_VERIFICATION -> ErrorCode.ACCOUNT_NOT_VERIFIED;
                case NO_LOGIN, ACTIVE -> ErrorCode.INVALID_CREDENTIALS;
            });
        }
        limiter.reset(userId);
        user.recordLogin(clock.instant());
        return sessions.open(user, deviceName);
    }

    /**
     * Mọi phiên cũ hết giá trị, thiết bị đang gọi nhận phiên mới. Đoán sai mật khẩu hiện tại đếm chung với đăng nhập.
     * Dạng của mật khẩu mới đã được kiểm tra ở tầng api.
     */
    @Transactional
    public Session changePassword(CurrentUser current, String currentPassword, String newPassword) {
        User user = users.lockById(current.userId()).orElseThrow();
        // Phiên có thể vừa bị đóng trong lúc chờ khóa.
        if (!sessions.isActive(current, user)) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        }
        if (!limiter.tryAcquire(user.id(), null)) {
            throw new BusinessException(ErrorCode.RATE_LIMITED);
        }
        if (!passwords.matches(currentPassword, user.passwordHash())) {
            throw new BusinessException(ErrorCode.CURRENT_PASSWORD_WRONG);
        }
        limiter.reset(user.id());
        user.changePassword(passwords.hash(newPassword), clock.instant());
        return sessions.replaceAll(user, current);
    }

    @Transactional(readOnly = true)
    public Account account(CurrentUser current) {
        return accounts.read(users.findWithPermissions(current.userId()).orElseThrow());
    }
}

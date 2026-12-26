package com.gym.identity.application;

import com.gym.config.RealTime;
import com.gym.config.SecretToken;
import com.gym.identity.CurrentUser;
import com.gym.identity.application.AccessTokenService.AccessToken;
import com.gym.identity.application.AccessTokenService.Claims;
import com.gym.identity.domain.RefreshToken;
import com.gym.identity.domain.RefreshTokenRepository;
import com.gym.identity.domain.User;
import com.gym.identity.domain.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Chuỗi phiên trên từng thiết bị. Mọi mốc thời gian theo giờ thật. */
@Service
public class SessionService {

    private final UserRepository users;
    private final RefreshTokenRepository tokens;
    private final AccessTokenService accessTokens;
    private final RealTime realTime;

    SessionService(
            UserRepository users, RefreshTokenRepository tokens, AccessTokenService accessTokens, RealTime realTime) {
        this.users = users;
        this.tokens = tokens;
        this.accessTokens = accessTokens;
        this.realTime = realTime;
    }

    /** Đọc lại CSDL ở mỗi yêu cầu: khóa tài khoản, đăng xuất, đổi mật khẩu có hiệu lực ngay. */
    @Transactional(readOnly = true)
    public Optional<AuthenticatedUser> authenticate(String accessToken) {
        Optional<Claims> claims = accessTokens.parse(accessToken);
        if (claims.isEmpty()) {
            return Optional.empty();
        }
        UUID sessionId = claims.get().sessionId();
        return users.findWithPermissions(claims.get().userId())
                .filter(User::canLogin)
                .filter(user -> tokens.isFamilyActive(sessionId, user.id(), realTime.now()))
                .map(user -> new AuthenticatedUser(
                        new CurrentUser(user.id(), sessionId, user.mustChangePassword()),
                        user.role().permissionCodes()));
    }

    /** Nơi gọi đã khóa dòng người dùng. */
    @Transactional(propagation = Propagation.MANDATORY)
    Session open(User user, String deviceName) {
        return issue(user, UUID.randomUUID(), deviceName, realTime.now());
    }

    /**
     * Đổi refresh token lấy phiên mới. Trả rỗng chứ không ném lỗi, để việc thu hồi chuỗi vẫn được lưu.
     *
     * <p>Token đã xoay vòng mà bị dùng lại là dấu hiệu bị đánh cắp: thu hồi cả chuỗi. Ngoại lệ là trong
     * {@link RefreshToken#REUSE_GRACE}, khi hai yêu cầu (hai thẻ trình duyệt) cùng gửi một token.
     */
    @Transactional
    public Optional<Session> refresh(String refreshToken) {
        String hash = SecretToken.hash(refreshToken);
        Optional<User> found = tokens.findUserIdByTokenHash(hash).flatMap(users::lockById);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        User user = found.get();
        RefreshToken token = tokens.findByTokenHash(hash).orElseThrow();
        Instant now = realTime.now();
        if (!user.canLogin()) {
            tokens.revokeAll(user.id(), now);
            return Optional.empty();
        }
        if (token.isRevoked()) {
            if (!token.isWithinReuseGrace(now) || !tokens.isFamilyActive(token.familyId(), user.id(), now)) {
                tokens.revokeFamily(token.familyId(), now);
                return Optional.empty();
            }
        } else if (token.isExpired(now)) {
            return Optional.empty();
        } else {
            token.rotate(now);
        }
        return Optional.of(issue(user, token.familyId(), token.deviceName(), now));
    }

    @Transactional
    public void close(CurrentUser current) {
        users.lockById(current.userId()).orElseThrow();
        tokens.revokeFamily(current.sessionId(), realTime.now());
    }

    /** Thiết bị khác phải đăng nhập lại; thiết bị đang dùng giữ phiên. Nơi gọi đã khóa dòng người dùng. */
    @Transactional(propagation = Propagation.MANDATORY)
    void closeOthers(CurrentUser current) {
        Instant now = realTime.now();
        tokens.revokeOtherFamilies(current.userId(), current.sessionId(), now);
        tokens.endReuseGrace(current.sessionId(), now);
    }

    private Session issue(User user, UUID familyId, String deviceName, Instant now) {
        String refreshToken = SecretToken.generate();
        tokens.save(new RefreshToken(user.id(), SecretToken.hash(refreshToken), familyId, deviceName, now));
        AccessToken accessToken = accessTokens.issue(user.id(), familyId);
        return new Session(accessToken.value(), accessToken.expiresAt(), refreshToken, Account.of(user));
    }
}

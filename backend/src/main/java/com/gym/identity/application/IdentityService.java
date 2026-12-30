package com.gym.identity.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.identity.AccountDetails;
import com.gym.identity.AccountInfo;
import com.gym.identity.IdentityApi;
import com.gym.identity.domain.EmailDeliveryException;
import com.gym.identity.domain.EmailSender;
import com.gym.identity.domain.Role;
import com.gym.identity.domain.RoleRepository;
import com.gym.identity.domain.TemporaryPassword;
import com.gym.identity.domain.User;
import com.gym.identity.domain.UserRepository;
import com.gym.identity.domain.UserStatus;
import java.time.Clock;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.function.LongConsumer;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** Tạo và sửa tài khoản tự mở transaction, vì mật khẩu tạm phải được gửi khi không có transaction nào đang mở. */
@Service
class IdentityService implements IdentityApi {

    private static final Logger log = LoggerFactory.getLogger(IdentityService.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final UnverifiedAccounts unverified;
    private final SessionService sessions;
    private final PasswordHasher passwords;
    private final EmailSender emails;
    private final SettingService settings;
    private final TransactionTemplate transaction;
    private final Clock clock;

    IdentityService(
            UserRepository users,
            RoleRepository roles,
            UnverifiedAccounts unverified,
            SessionService sessions,
            PasswordHasher passwords,
            EmailSender emails,
            SettingService settings,
            TransactionTemplate transaction,
            Clock clock) {
        this.users = users;
        this.roles = roles;
        this.unverified = unverified;
        this.sessions = sessions;
        this.passwords = passwords;
        this.emails = emails;
        this.settings = settings;
        this.transaction = transaction;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isInService(long userId) {
        return users.findById(userId)
                .filter(user -> user.status() == UserStatus.ACTIVE || user.status() == UserStatus.NO_LOGIN)
                .isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, AccountInfo> findAccounts(Collection<Long> userIds) {
        return userIds.isEmpty() ? Map.of() : users.findAllByIds(userIds).stream()
                .map(user -> new AccountInfo(
                        user.id(), user.fullName(), user.email(), user.phone(), user.status().name(), user.canLogin()))
                .collect(Collectors.toMap(AccountInfo::userId, Function.identity()));
    }

    @Override
    public void createTrainer(AccountDetails details, LongConsumer inSameTransaction) {
        unverified.requireFree(details.email(), details.phone(), null);
        String passwordHash = sendTemporaryPassword(details.email());
        transaction.executeWithoutResult(tx -> {
            unverified.replace(details.email(), details.phone(), null);
            Role role = roles.findByCode(Role.TRAINER).orElseThrow();
            User user = users.save(User.trainer(
                    role, details.fullName(), details.email(), details.phone(), passwordHash, clock.instant()));
            inSameTransaction.accept(user.id());
        });
    }

    @Override
    public void updateTrainer(long userId, AccountDetails details, Runnable inSameTransaction) {
        unverified.requireFree(details.email(), details.phone(), userId);
        User before = users.findById(userId).orElseThrow();
        boolean reinvite = before.mustChangePassword() && !details.email().equals(before.email());
        String passwordHash = reinvite ? sendTemporaryPassword(details.email()) : null;
        transaction.executeWithoutResult(tx -> {
            inSameTransaction.run();
            unverified.replace(details.email(), details.phone(), userId);
            User user = users.lockById(userId).orElseThrow();
            user.updateDetails(details.fullName(), details.email(), details.phone(), clock.instant());
            // Trong lúc gửi thư, người này có thể đã tự đặt mật khẩu: không ghi đè.
            if (passwordHash != null && user.mustChangePassword()) {
                user.resetPassword(passwordHash, clock.instant());
                sessions.closeAll(user);
            }
        });
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean lock(long userId) {
        // Đăng nhập cũng khóa dòng này: phiên đang mở dở phải xong trước rồi mới bị đóng.
        User user = users.lockById(userId).orElseThrow();
        boolean locked = user.lock(clock.instant());
        if (locked) {
            sessions.closeAll(user);
        }
        return locked;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean unlock(long userId) {
        return users.lockById(userId).orElseThrow().unlock(clock.instant());
    }

    /** Trả về bản băm; mật khẩu chỉ có trong thư. */
    private String sendTemporaryPassword(String email) {
        String password = TemporaryPassword.generate();
        String passwordHash = passwords.hash(password);
        try {
            emails.send(email, "Tài khoản huấn luyện viên", """
                    %s đã tạo tài khoản huấn luyện viên cho bạn.
                    Email đăng nhập: %s
                    Mật khẩu tạm: %s
                    Bạn cần đổi mật khẩu ở lần đăng nhập đầu tiên.
                    Nếu bạn không phải huấn luyện viên của phòng tập, hãy bỏ qua thư này.
                    """.formatted(settings.getString(SettingKey.GYM_NAME), email, password));
        } catch (EmailDeliveryException e) {
            log.warn("Chưa gửi được mật khẩu tạm: {}", e.getMessage());
            throw new BusinessException(ErrorCode.EMAIL_UNAVAILABLE);
        }
        return passwordHash;
    }
}

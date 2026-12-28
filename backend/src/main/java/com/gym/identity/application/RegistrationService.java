package com.gym.identity.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.identity.MemberProfiles;
import com.gym.identity.application.OtpService.IssuedOtp;
import com.gym.identity.application.OtpService.OtpCheck;
import com.gym.identity.domain.EmailDeliveryException;
import com.gym.identity.domain.EmailSender;
import com.gym.identity.domain.LoginIdentifier;
import com.gym.identity.domain.OtpCode;
import com.gym.identity.domain.OtpPurpose;
import com.gym.identity.domain.Role;
import com.gym.identity.domain.RoleRepository;
import com.gym.identity.domain.User;
import com.gym.identity.domain.UserRepository;
import com.gym.identity.domain.UserStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Member tự đăng ký và xác thực email. Các phương thức tự mở transaction thay vì dùng {@code @Transactional}, vì email
 * chỉ được gửi sau khi transaction đã đóng.
 */
@Service
public class RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final MemberProfiles members;
    private final OtpService otp;
    private final SessionService sessions;
    private final PasswordHasher passwords;
    private final EmailSender emails;
    private final SettingService settings;
    private final TransactionTemplate transaction;
    private final Clock clock;

    RegistrationService(
            UserRepository users,
            RoleRepository roles,
            MemberProfiles members,
            OtpService otp,
            SessionService sessions,
            PasswordHasher passwords,
            EmailSender emails,
            SettingService settings,
            TransactionTemplate transaction,
            Clock clock) {
        this.users = users;
        this.roles = roles;
        this.members = members;
        this.otp = otp;
        this.sessions = sessions;
        this.passwords = passwords;
        this.emails = emails;
        this.settings = settings;
        this.transaction = transaction;
        this.clock = clock;
    }

    public OtpTicket register(Registration form) {
        String passwordHash = passwords.hash(form.password());
        return deliver(transaction.execute(tx -> {
            replaceUnverified(form.email(), form.phone());
            Instant now = clock.instant();
            Role role = roles.findByCode(Role.MEMBER).orElseThrow();
            User user = users.save(User.selfRegistered(
                    role, form.fullName(), form.email(), form.phone(), passwordHash, now));
            members.createForApp(user.id(), form.gender(), form.dateOfBirth());
            return otp.issue(form.email(), OtpPurpose.REGISTER);
        }));
    }

    /** Email không có tài khoản chờ xác thực: trả lời như bình thường, không gửi gì. */
    public OtpTicket resend(String email) {
        String normalized = LoginIdentifier.normalizeEmail(email);
        Optional<IssuedOtp> issued = transaction.execute(tx -> lockUnverified(normalized)
                .map(user -> otp.issue(normalized, OtpPurpose.REGISTER)));
        return issued.map(this::deliver).orElseGet(() -> otp.emptyTicket(normalized));
    }

    public Session verify(String email, String code, String deviceName) {
        String normalized = LoginIdentifier.normalizeEmail(email);
        Outcome outcome = transaction.execute(tx -> {
            User user = lockUnverified(normalized).orElse(null);
            if (user == null) {
                return new Outcome(OtpCheck.INVALID, null);
            }
            OtpCheck check = otp.check(normalized, OtpPurpose.REGISTER, code);
            if (check != OtpCheck.ACCEPTED) {
                return new Outcome(check, null);
            }
            Instant now = clock.instant();
            user.verifyEmail(now);
            user.recordLogin(now);
            return new Outcome(check, sessions.open(user, deviceName));
        });
        // Ném lỗi sau khi transaction đã lưu số lần sai.
        return switch (outcome.check()) {
            case ACCEPTED -> outcome.session();
            case INVALID -> throw new BusinessException(ErrorCode.OTP_INVALID);
            case EXPIRED -> throw new BusinessException(ErrorCode.OTP_EXPIRED);
            case BLOCKED -> throw new BusinessException(ErrorCode.OTP_TOO_MANY_ATTEMPTS);
        };
    }

    /**
     * Tài khoản chưa xác thực không giữ chỗ email, SĐT: nếu không, người gõ sai email sẽ không đăng ký lại được. Khóa
     * dòng rồi mới xét trạng thái, để không xóa tài khoản vừa được xác thực.
     */
    private void replaceUnverified(String email, String phone) {
        List<User> holders = users.lockByEmailOrPhone(email, phone);
        for (User holder : holders) {
            if (holder.status() != UserStatus.PENDING_VERIFICATION) {
                throw new BusinessException(
                        email.equals(holder.email()) ? ErrorCode.EMAIL_TAKEN : ErrorCode.PHONE_TAKEN);
            }
        }
        if (!holders.isEmpty()) {
            List<Long> ids = holders.stream().map(User::id).toList();
            members.deleteUnverified(ids);
            users.deleteUnverified(ids);
        }
    }

    private Optional<User> lockUnverified(String email) {
        return users.findIdByEmailOrPhone(email)
                .flatMap(users::lockById)
                .filter(user -> user.status() == UserStatus.PENDING_VERIFICATION);
    }

    private OtpTicket deliver(IssuedOtp issued) {
        String gym = settings.getString(SettingKey.GYM_NAME);
        try {
            // Không đưa họ tên vào thư: đó là chữ do người lạ nhập.
            emails.send(issued.ticket().email(), "Mã xác thực đăng ký", """
                    Mã xác thực để đăng ký tài khoản %s là %s.

                    Mã có hiệu lực trong %d phút và chỉ dùng được một lần.

                    Nếu bạn không đăng ký, hãy bỏ qua thư này và không đưa mã cho ai.
                    """.formatted(gym, issued.code(), OtpCode.LIFETIME.toMinutes()));
        } catch (EmailDeliveryException e) {
            otp.cancel(issued.id());
            log.warn("Chưa gửi được mã xác thực: {}", e.getMessage());
            throw new BusinessException(ErrorCode.EMAIL_UNAVAILABLE);
        }
        return issued.ticket();
    }

    private record Outcome(OtpCheck check, Session session) {
    }
}

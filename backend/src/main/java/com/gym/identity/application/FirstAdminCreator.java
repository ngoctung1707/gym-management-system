package com.gym.identity.application;

import com.gym.identity.domain.LoginIdentifier;
import com.gym.identity.domain.PasswordPolicy;
import com.gym.identity.domain.Role;
import com.gym.identity.domain.RoleRepository;
import com.gym.identity.domain.User;
import com.gym.identity.domain.UserRepository;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Tạo Admin đầu tiên từ {@code .env} khi chưa có Admin nào. Có rồi thì không đụng tới, kể cả khi {@code .env} đổi. */
@Component
class FirstAdminCreator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdminCreator.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordHasher passwords;
    private final Clock clock;
    private final String email;
    private final String initialPassword;

    FirstAdminCreator(
            UserRepository users,
            RoleRepository roles,
            PasswordHasher passwords,
            Clock clock,
            @Value("${gym.admin.email}") String email,
            @Value("${gym.admin.initial-password}") String initialPassword) {
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.clock = clock;
        this.email = LoginIdentifier.normalizeEmail(email);
        this.initialPassword = initialPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.existsByRoleExceptEmail(Role.ADMIN, User.SYSTEM_EMAIL)) {
            return;
        }
        if (email.isEmpty() || initialPassword.isEmpty()) {
            log.warn("Chưa có Admin: đặt ADMIN_EMAIL và ADMIN_INITIAL_PASSWORD trong .env rồi khởi động lại");
            return;
        }
        if (!LoginIdentifier.isEmail(email) || users.existsByEmail(email)) {
            throw new IllegalStateException("ADMIN_EMAIL trong .env không phải email hoặc đã có tài khoản dùng");
        }
        if (!PasswordPolicy.isAcceptable(initialPassword)) {
            throw new IllegalStateException("ADMIN_INITIAL_PASSWORD trong .env phải từ " + PasswordPolicy.MIN_LENGTH
                    + " ký tự và không quá " + PasswordPolicy.MAX_BYTES + " byte");
        }
        Role admin = roles.findByCode(Role.ADMIN).orElseThrow();
        users.save(User.firstAdmin(
                admin, "Quản trị viên", email, passwords.hash(initialPassword), clock.instant()));
        log.info("Đã tạo Admin đầu tiên, phải đổi mật khẩu ở lần đăng nhập đầu");
    }
}

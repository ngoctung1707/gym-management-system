package com.gym.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gym.TestcontainersConfiguration;
import com.gym.identity.domain.RoleRepository;
import com.gym.identity.domain.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class FirstAdminCreatorTests {

    private static final Instant NOW = Instant.parse("2026-12-27T01:00:00Z");
    private static final String PASSWORD = "mat-khau-tam";

    @Autowired
    private UserRepository users;

    @Autowired
    private RoleRepository roles;

    @Autowired
    private PasswordHasher passwords;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void taoAdminPhaiDoiMatKhau() {
        run(" Chu@Gym.Test ", PASSWORD);

        assertThat(admins()).singleElement().satisfies(admin -> {
            assertThat(admin).containsEntry("email", "chu@gym.test")
                    .containsEntry("status", "ACTIVE")
                    .containsEntry("must_change_password", true);
            assertThat(passwords.matches(PASSWORD, (String) admin.get("password_hash"))).isTrue();
        });
        assertThat(jdbc.queryForObject(
                        "SELECT created_at FROM app_user WHERE email = 'chu@gym.test'", OffsetDateTime.class))
                .isEqualTo(NOW.atOffset(ZoneOffset.UTC));
    }

    @Test
    void daCoAdminThiKhongTaoThem() {
        run("chu@gym.test", PASSWORD);
        run("chu@gym.test", "mat-khau-khac");
        run("nguoi-khac@gym.test", PASSWORD);

        assertThat(admins()).singleElement().satisfies(admin ->
                assertThat(passwords.matches(PASSWORD, (String) admin.get("password_hash"))).isTrue());
    }

    @Test
    void thieuBienThiBoQua() {
        run("", "");
        run("chu@gym.test", "");
        run("", PASSWORD);

        assertThat(admins()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "khong-phai-email, mat-khau-tam, ADMIN_EMAIL",
        "system@gym.local, mat-khau-tam, ADMIN_EMAIL",
        "chu@gym.test, ngan, ADMIN_INITIAL_PASSWORD",
        // Giá trị mẫu trong .env.example.
        "admin@example.com, doi-di, ADMIN_INITIAL_PASSWORD"
    })
    void bienSaiThiBaoRoVaKhongLoMatKhau(String email, String password, String variable) {
        assertThatThrownBy(() -> run(email, password))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(variable)
                .hasMessageNotContaining(password);
    }

    private void run(String email, String password) {
        new FirstAdminCreator(users, roles, passwords, Clock.fixed(NOW, ZoneOffset.UTC), email, password).run(null);
        entityManager.flush();
    }

    private List<Map<String, Object>> admins() {
        return jdbc.queryForList("""
                SELECT u.* FROM app_user u JOIN role r ON r.id = u.role_id
                WHERE r.code = 'ADMIN' AND u.email <> 'system@gym.local'""");
    }
}

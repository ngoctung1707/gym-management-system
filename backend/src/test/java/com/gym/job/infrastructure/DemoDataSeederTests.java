package com.gym.job.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gym.DemoLogin;
import com.gym.TestcontainersConfiguration;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class DemoDataSeederTests {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate MONDAY = LocalDate.of(2030, 3, 4);
    private static final String PASSWORD = "mat-khau-demo";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void chayLaiKhongTaoTrung() {
        Map<String, Long> empty = rowCounts();
        seed(MONDAY, PASSWORD);
        Map<String, Long> first = rowCounts();

        seed(MONDAY, PASSWORD);
        seed(MONDAY.plusDays(3), "mat-khau-khac");

        assertThat(rowCounts()).isEqualTo(first);
        assertThat(first.get("member") - empty.get("member")).isEqualTo(47);
        assertThat(first.get("trainer") - empty.get("trainer")).isEqualTo(2);
        assertThat(first.get("check_in")).isGreaterThan(300);
        assertThat(first.get("promotion") - empty.get("promotion")).isOne();
        // Phần do thuật toán sinh ra: chỉ số cơ thể ở DemoBodyMetricSeeder, còn lại để cho T1-09, T1-11, T1-12.
        assertThat(first).containsEntry("body_metric", 0L).containsEntry("body_assessment", 0L)
                .containsEntry("workout_plan", 0L).containsEntry("workout_session", 0L)
                .containsEntry("workout_log", 0L).containsEntry("appointment", 0L);
    }

    /** Kết quả không phụ thuộc thứ trong tuần của ngày chạy. */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6})
    void moiNhanVatDungTrangThaiDuChayVaoThuNao(int weekday) {
        LocalDate today = MONDAY.plusDays(weekday);

        seed(today, PASSWORD);

        assertThat(membership("ha")).containsEntry("package", "Gói 3 tháng + 8 buổi PT")
                .containsEntry("status", "ACTIVE").containsEntry("trainer", "minh@example.com");
        assertThat(jdbc.queryForObject("""
                SELECT b.total - b.used - b.reserved FROM pt_session_balance b
                JOIN membership m ON m.id = b.membership_id JOIN member me ON me.id = m.member_id
                JOIN app_user u ON u.id = me.user_id WHERE u.email = 'ha@example.com'""", Integer.class)).isEqualTo(6);
        assertThat(checkIns("ha")).hasSizeGreaterThanOrEqualTo(9);
        assertThat(membership("an")).containsEntry("status", "ACTIVE").containsEntry("trainer", "minh@example.com");
        assertThat(membership("khang")).containsEntry("package", "Gói 3 tháng").containsEntry("status", "ACTIVE")
                .containsEntry("trainer", null);
        assertThat(checkIns("khang")).doesNotContain(today).contains(today.minusDays(7));
        assertThat(membership("nam")).containsEntry("status", "ACTIVE").containsEntry("trainer", "minh@example.com");
        assertThat(checkIns("nam").getLast().plusDays(15)).isEqualTo(today.minusDays(1));
        assertThat(membership("mai")).containsEntry("status", "ACTIVE")
                .containsEntry("end_date", java.sql.Date.valueOf(today.plusDays(5)));
        assertThat(membership("binh")).containsEntry("status", "EXPIRED")
                .containsEntry("end_date", java.sql.Date.valueOf(today.minusDays(1)));
        assertThat(jdbc.queryForMap("""
                SELECT u.status, u.email, u.password_hash, m.guardian_name,
                       extract(year FROM age(?::date, m.date_of_birth))::int AS age,
                       (SELECT count(*) FROM consent_record c WHERE c.member_id = m.id AND c.type = 'GUARDIAN') AS consents
                FROM member m JOIN app_user u ON u.id = m.user_id WHERE u.full_name = 'Bùi Khoa'""", today))
                .containsEntry("status", "NO_LOGIN").containsEntry("email", null).containsEntry("password_hash", null)
                .containsEntry("guardian_name", "Bùi Văn Thành").containsEntry("age", 17).containsEntry("consents", 1L);
        assertConsistent(today);
    }

    private void assertConsistent(LocalDate today) {
        assertNone("người lớn dưới 18 tuổi", """
                SELECT count(*) FROM member m JOIN app_user u ON u.id = m.user_id
                WHERE u.status <> 'NO_LOGIN' AND m.date_of_birth > ?::date - interval '18 years'""", today);
        assertNone("trạng thái gói sai ngày", """
                SELECT count(*) FROM membership
                WHERE (status = 'ACTIVE') <> (? BETWEEN start_date AND end_date)""", today);
        assertNone("check-in ngoài hạn gói, sai hội viên, sai ngày hoặc chưa tới", """
                SELECT count(*) FROM check_in c JOIN membership m ON m.id = c.membership_id
                WHERE c.member_id <> m.member_id OR c.business_date NOT BETWEEN m.start_date AND m.end_date
                   OR c.business_date >= ?
                   OR (c.checked_in_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date <> c.business_date""", today);
        assertNone("gói không có đúng một thanh toán đủ tiền", """
                SELECT count(*) FROM membership m WHERE (
                  SELECT count(*) FROM payment p
                  WHERE p.membership_id = m.id AND p.status = 'SUCCESS' AND p.amount = m.price) <> 1""");
        // Cột có DEFAULT now() mà quên gán thì mang giờ của CSDL, tức là trước năm 2029.
        for (String column : List.of(
                "app_user.created_at", "app_user.updated_at", "member.created_at", "membership.created_at",
                "payment.created_at", "trainer_assignment.created_at", "consent_record.granted_at",
                "exercise.created_at", "exercise.updated_at")) {
            String table = column.substring(0, column.indexOf('.'));
            String condition = switch (table) {
                case "app_user" -> " AND email LIKE '%@example.com'";
                case "exercise" -> " AND status = 'PENDING_REVIEW'";
                default -> "";
            };
            assertNone(column + " theo giờ của CSDL",
                    "SELECT count(*) FROM " + table + " WHERE " + column + " < '2029-01-01'" + condition);
        }
    }

    @Test
    void dangNhapDuocBangMatKhauDemoVaKhongLuuMatKhauTho() throws Exception {
        seed(MONDAY, PASSWORD);

        for (String email : List.of("minh@example.com", "ha@example.com", "hoivien40@example.com")) {
            assertThat(DemoLogin.status(mockMvc, email, PASSWORD)).as(email).isEqualTo(200);
        }
        assertThat(jdbc.queryForList("""
                SELECT DISTINCT password_hash FROM app_user WHERE email LIKE '%@example.com'""", String.class))
                .singleElement().asString().startsWith("$2").doesNotContain(PASSWORD);
    }

    @Test
    void thieuMatKhauThiBoQua() {
        Map<String, Long> before = rowCounts();

        seed(MONDAY, "");

        assertThat(rowCounts()).isEqualTo(before);
    }

    /** {@code doi-di} là giá trị mẫu trong .env.example. */
    @ParameterizedTest
    @ValueSource(strings = {"doi-di", "1234567"})
    void matKhauQuaNganThiBaoRoVaKhongLoMatKhau(String password) {
        assertThatThrownBy(() -> seed(MONDAY, password))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DEMO_PASSWORD")
                .hasMessageNotContaining(password);
    }

    private void seed(LocalDate today, String password) {
        Clock clock = Clock.fixed(today.atTime(7, 0).atZone(ZONE).toInstant(), ZONE);
        new DemoDataSeeder(jdbc, clock, password).run(null);
    }

    private void assertNone(String what, String sql, Object... args) {
        assertThat(jdbc.queryForObject(sql, Integer.class, args)).as(what).isZero();
    }

    private Map<String, Object> membership(String name) {
        return jdbc.queryForMap("""
                SELECT p.name AS package, m.status, m.end_date,
                       (SELECT tu.email FROM trainer_assignment a JOIN trainer t ON t.id = a.trainer_id
                        JOIN app_user tu ON tu.id = t.user_id
                        WHERE a.member_id = me.id AND a.status = 'ACTIVE') AS trainer
                FROM membership m JOIN membership_package p ON p.id = m.package_id
                JOIN member me ON me.id = m.member_id JOIN app_user u ON u.id = me.user_id
                WHERE u.email = ?""", name + "@example.com");
    }

    private List<LocalDate> checkIns(String name) {
        return jdbc.queryForList("""
                SELECT c.business_date FROM check_in c JOIN member m ON m.id = c.member_id
                JOIN app_user u ON u.id = m.user_id WHERE u.email = ? ORDER BY 1""",
                LocalDate.class, name + "@example.com");
    }

    private Map<String, Long> rowCounts() {
        Map<String, Long> counts = new TreeMap<>();
        jdbc.queryForList("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public' AND table_type = 'BASE TABLE'""", String.class)
                .forEach(table -> counts.put(table,
                        jdbc.queryForObject("SELECT count(*) FROM \"" + table + "\"", Long.class)));
        return counts;
    }
}

package com.gym.job.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.AdjustableClock;
import com.gym.TestcontainersConfiguration;
import com.gym.body.BodyApi;
import com.gym.plan.PlanApi;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import({TestcontainersConfiguration.class, AdjustableClock.Configuration.class})
@Transactional
class DemoPlanSeederTests {

    private static final LocalDate MONDAY = LocalDate.of(2030, 3, 4);

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private BodyApi body;

    @Autowired
    private PlanApi plans;

    @Autowired
    private AdjustableClock clock;

    @Autowired
    private EntityManager entityManager;

    /** Ngày check-in của nhân vật tính theo ngày tạo dữ liệu, nên thứ nào cũng phải ra kế hoạch hợp lệ. */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6})
    void taoDuocVaoMoiThuTrongTuan(int afterMonday) {
        LocalDate today = MONDAY.plusDays(afterMonday);
        clock.set(today + "T07:00:00");
        seedMembers();

        seedPlans();

        assertThat(plan("ha")).containsEntry("status", "ACTIVE").containsEntry("split", "FULL_BODY")
                .containsEntry("reviewer", "minh@example.com").containsEntry("days", "1,3,5");
        assertThat(plan("an")).containsEntry("status", "PENDING_REVIEW").containsEntry("reviewer", null);
        assertThat(plan("khang")).containsEntry("status", "ACTIVE").containsEntry("split", "UPPER_LOWER")
                .containsEntry("reviewer", null);
        assertThat(plan("khang").get("days").toString()).contains(String.valueOf(today.getDayOfWeek().getValue()));
        assertThat(plan("nam")).containsEntry("status", "ACTIVE").containsEntry("reviewer", "minh@example.com");
        assertThat(count("SELECT count(*) FROM workout_plan WHERE generated_by <> 'RULE'")).isZero();
        assertThat(count("SELECT count(*) FROM plan_generation")).isZero();
        assertThat(count("""
                SELECT count(*) FROM workout_plan_exercise e JOIN workout_plan_session s ON s.id = e.plan_session_id
                JOIN workout_plan p ON p.id = s.plan_id JOIN training_profile t ON t.member_id = p.member_id
                JOIN exercise_contraindication c ON c.exercise_id = e.exercise_id
                WHERE c.body_region = ANY (t.injured_regions)""")).isZero();
        assertThat(count("SELECT count(*) FROM workout_session WHERE scheduled_date < '" + today + "'")).isZero();
        assertThat(count("""
                SELECT count(*) FROM workout_session s JOIN member m ON m.id = s.member_id
                JOIN app_user u ON u.id = m.user_id WHERE u.email = 'khang@example.com' AND s.status = 'PLANNED'
                AND s.scheduled_date = '""" + today + "'")).isOne();
    }

    @Test
    void chayLaiKhongTaoThem() {
        clock.set(MONDAY + "T07:00:00");
        seedMembers();
        seedPlans();
        clock.set(MONDAY.plusDays(9) + "T07:00:00");
        seedPlans();

        assertThat(count("SELECT count(*) FROM workout_plan")).isEqualTo(4);
        assertThat(count("SELECT count(*) FROM training_profile")).isEqualTo(4);
    }

    /** CSDL demo tạo từ trước T1-09: ngày tập theo lịch sử vào cửa đã có, không tính lại theo hôm nay. */
    @Test
    void boSungChoCsdlDemoCu() {
        clock.set(MONDAY.plusDays(1) + "T07:00:00");
        seedMembers();
        jdbc.update("""
                UPDATE membership SET status = 'EXPIRED' WHERE member_id =
                (SELECT m.id FROM member m JOIN app_user u ON u.id = m.user_id WHERE u.email = 'nam@example.com')""");
        clock.set(MONDAY.plusDays(10) + "T07:00:00");

        seedPlans();

        assertThat(plan("khang")).containsEntry("days", "2,3,5,6");
        assertThat(count("SELECT count(*) FROM workout_plan")).isEqualTo(3);
    }

    private void seedMembers() {
        new DemoDataSeeder(jdbc, clock, "mat-khau-demo").run(null);
        new DemoBodyMetricSeeder(jdbc, body, clock).run(null);
        entityManager.flush();
    }

    private void seedPlans() {
        new DemoPlanSeeder(jdbc, body, plans, clock).run(null);
        entityManager.flush();
        jdbc.execute("SET CONSTRAINTS ALL IMMEDIATE");
        jdbc.execute("SET CONSTRAINTS ALL DEFERRED");
        entityManager.clear();
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }

    private Map<String, Object> plan(String name) {
        List<Map<String, Object>> found = jdbc.queryForList("""
                SELECT p.status, s.code AS split, r.email AS reviewer,
                       (SELECT string_agg(x.day_of_week::text, ',' ORDER BY x.day_of_week)
                        FROM workout_plan_session x WHERE x.plan_id = p.id) AS days
                FROM workout_plan p JOIN workout_split s ON s.id = p.split_id JOIN member m ON m.id = p.member_id
                JOIN app_user u ON u.id = m.user_id LEFT JOIN app_user r ON r.id = p.reviewed_by_id
                WHERE u.email = ?""", name + "@example.com");
        assertThat(found).hasSize(1);
        return found.getFirst();
    }
}

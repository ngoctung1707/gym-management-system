package com.gym.job.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.gym.AdjustableClock;
import com.gym.TestcontainersConfiguration;
import com.gym.body.BodyApi;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import({TestcontainersConfiguration.class, AdjustableClock.Configuration.class})
@Transactional
class DemoBodyMetricSeederTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private BodyApi body;

    @Autowired
    private AdjustableClock clock;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    @BeforeEach
    void seedMembers() {
        clock.set("2030-03-04T07:00:00");
        new DemoDataSeeder(jdbc, clock, "mat-khau-demo").run(null);
    }

    @Test
    void moiNhanVatDungKetQua() {
        seed();

        assertThat(latest()).extracting(Latest::name, Latest::impact, Latest::findings).containsExactlyInAnyOrder(
                tuple("ha", "HIGH", ""),
                tuple("an", "MODERATE", "HIGH_BODY_FAT:MEASURED"),
                tuple("khang", "HIGH", ""),
                tuple("nam", "LOW", "HIGH_BMI:MEASURED"),
                tuple("mai", "MODERATE", "HIGH_BODY_FAT:ESTIMATED"));
        assertThat(count("body_metric")).isEqualTo(7);
        assertThat(count("body_assessment")).isEqualTo(7);
    }

    @Test
    void chayLaiKhongTaoThem() {
        seed();
        clock.set("2030-03-10T07:00:00");
        seed();

        assertThat(count("body_metric")).isEqualTo(7);
    }

    /** CSDL demo tạo từ trước T1-06, trong đó có người đã tự nhập. */
    @Test
    void boSungChoCsdlDemoCuNhungKhongDungToiNguoiDaNhap() {
        jdbc.update("""
                INSERT INTO body_metric(member_id, source, measured_at, weight_kg, height_cm)
                SELECT m.id, 'MANUAL', '2030-03-01T00:00:00Z', 60, 165 FROM member m
                JOIN app_user u ON u.id = m.user_id WHERE u.email = 'ha@example.com'""");

        seed();

        assertThat(count("body_metric")).isEqualTo(5);
    }

    @Test
    void chuaCoNhanVatThiBoQua() {
        jdbc.update("UPDATE app_user SET email = 'khac-' || email WHERE email LIKE '%@example.com'");

        seed();

        assertThat(count("body_metric")).isZero();
    }

    private void seed() {
        new DemoBodyMetricSeeder(jdbc, body, clock).run(null);
        entityManager.flush();
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }

    private List<Latest> latest() {
        return jdbc.query("""
                SELECT split_part(u.email, '@', 1) AS name, a.max_impact_level,
                       coalesce((SELECT string_agg(f.type || ':' || f.basis, ',') FROM body_assessment_finding f
                                 WHERE f.assessment_id = a.id), '') AS findings
                FROM body_assessment a JOIN member m ON m.id = a.member_id JOIN app_user u ON u.id = m.user_id
                WHERE a.id = (SELECT max(id) FROM body_assessment WHERE member_id = m.id)""",
                (row, i) -> new Latest(row.getString(1), row.getString(2), row.getString(3)));
    }

    private record Latest(String name, String impact, String findings) {
    }
}

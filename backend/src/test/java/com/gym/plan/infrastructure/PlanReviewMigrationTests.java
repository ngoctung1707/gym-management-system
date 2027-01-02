package com.gym.plan.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.TestcontainersConfiguration;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** V7 chạy trên CSDL đã có kế hoạch từ T1-09. */
@SpringJUnitConfig
@Import(TestcontainersConfiguration.class)
class PlanReviewMigrationTests {

    private static final String DATABASE = "nang_cap_v7";

    @Autowired
    private PostgreSQLContainer postgres;

    @Test
    void keHoachCuCoMocThoiGianVaVungChanThuongRong() {
        postgres.start();
        new JdbcTemplate(dataSource(postgres.getDatabaseName())).execute("CREATE DATABASE " + DATABASE);
        DriverManagerDataSource database = dataSource(DATABASE);
        JdbcTemplate jdbc = new JdbcTemplate(database);
        migrate(database, "6");
        jdbc.update("""
                INSERT INTO app_user(role_id, full_name, email, status, password_hash)
                SELECT id, 'Người thử', 'cu@gym.test', 'ACTIVE', 'x' FROM role WHERE code = 'MEMBER'""");
        jdbc.update("""
                INSERT INTO member(user_id, member_code, gender, date_of_birth, qr_secret)
                SELECT id, 'T1', 'FEMALE', '2000-01-01', 'qr' FROM app_user WHERE email = 'cu@gym.test'""");
        jdbc.update("""
                INSERT INTO workout_plan(member_id, goal_id, split_id, level, available_days, max_session_minutes, status,
                                         generated_by, created_by_id, start_date, end_date, reviewed_at, created_at, archived_at)
                SELECT m.id, (SELECT min(id) FROM training_goal), (SELECT min(id) FROM workout_split), 'BEGINNER', '{1}', 60,
                       p.status, 'RULE', m.user_id, '2030-01-07', '2030-03-03', p.reviewed::timestamptz,
                       '2030-01-01T00:00:00Z', p.archived::timestamptz
                FROM member m, (VALUES ('PENDING_REVIEW', NULL, NULL), ('ACTIVE', '2030-01-02T00:00:00Z', NULL),
                                       ('ARCHIVED', '2030-01-02T00:00:00Z', '2030-01-03T00:00:00Z'))
                               AS p(status, reviewed, archived)""");

        migrate(database, "7");

        assertThat(jdbc.queryForList("""
                SELECT status || ' ' || to_char(status_changed_at AT TIME ZONE 'UTC', 'DD') || ' ' || cardinality(injured_regions)
                FROM workout_plan ORDER BY id""", String.class))
                .containsExactly("PENDING_REVIEW 01 0", "ACTIVE 02 0", "ARCHIVED 03 0");
    }

    private static void migrate(DriverManagerDataSource database, String target) {
        Flyway.configure().dataSource(database).target(target).load().migrate();
    }

    private DriverManagerDataSource dataSource(String database) {
        return new DriverManagerDataSource(
                "jdbc:postgresql://" + postgres.getHost() + ":" + postgres.getMappedPort(5432) + "/" + database,
                postgres.getUsername(), postgres.getPassword());
    }
}

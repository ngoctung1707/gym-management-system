package com.gym;

import static org.assertj.core.api.Assertions.assertThat;

import com.gymtest.TimeSample;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Giờ, ngày và mốc thời gian không bị lệch giữa Java và PostgreSQL.
 *
 * <p>Mỗi chiều đi qua Hibernate đúng một lần, chiều còn lại dùng SQL: ghi rồi đọc lại đều qua Hibernate thì hai lần
 * lệch bù nhau và không lộ lỗi.
 */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@Import({TestcontainersConfiguration.class, TimeMappingTests.SampleEntityConfiguration.class})
class TimeMappingTests {

    private static final LocalTime START_TIME = LocalTime.of(8, 0);
    private static final LocalDate DAY = LocalDate.of(2026, 12, 26);
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-25T18:30:00Z");

    private static TimeZone originalTimeZone;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TransactionTemplate transaction;

    /** Chạy trước khi Spring tạo context. Ở UTC thì không lộ lỗi, nên không dựa vào múi giờ của máy. */
    @BeforeAll
    static void useVietnamTimeZone() {
        originalTimeZone = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
    }

    @AfterAll
    static void restoreTimeZone() {
        TimeZone.setDefault(originalTimeZone);
    }

    @BeforeEach
    void createTable() {
        jdbc.execute("CREATE TABLE time_sample (id bigint PRIMARY KEY, start_time time, day date, occurred_at timestamptz)");
    }

    @AfterEach
    void dropTable() {
        jdbc.execute("DROP TABLE time_sample");
    }

    @Test
    void ghiQuaHibernateCsdlLuuDungGiaTri() {
        TimeSample sample = new TimeSample();
        sample.id = 1L;
        sample.startTime = START_TIME;
        sample.day = DAY;
        sample.occurredAt = OCCURRED_AT;
        transaction.executeWithoutResult(status -> entityManager.persist(sample));

        Map<String, Object> raw = jdbc.queryForMap("""
                SELECT start_time::text AS start_time, day::text AS day,
                       (occurred_at AT TIME ZONE 'UTC')::text AS occurred_at
                FROM time_sample WHERE id = 1""");

        assertThat(raw).isEqualTo(Map.of(
                "start_time", "08:00:00",
                "day", "2026-12-26",
                "occurred_at", "2026-12-25 18:30:00"));
    }

    @Test
    void ghiBangSqlHibernateDocDungGiaTri() {
        jdbc.update("INSERT INTO time_sample VALUES (2, '08:00', '2026-12-26', '2026-12-25T18:30:00Z')");

        TimeSample sample = transaction.execute(status -> entityManager.find(TimeSample.class, 2L));

        assertThat(sample)
                .extracting(s -> s.startTime, s -> s.day, s -> s.occurredAt)
                .containsExactly(START_TIME, DAY, OCCURRED_AT);
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EntityScan(basePackageClasses = {GymApplication.class, TimeSample.class})
    static class SampleEntityConfiguration {
    }
}

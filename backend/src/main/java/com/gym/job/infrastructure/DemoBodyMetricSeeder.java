package com.gym.job.infrastructure;

import com.gym.body.BodyApi;
import com.gym.body.BodyFatMethod;
import com.gym.body.BodyMeasurement;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Chỉ số cơ thể của các nhân vật demo, lưu qua service thật để có đánh giá thật. Chạy sau {@link DemoDataSeeder}. Người đã
 * có chỉ số thì bỏ qua, nên CSDL demo tạo từ trước cũng được bổ sung.
 *
 * <p>Ngô Bình cố ý không có, để xem màn trống. Bùi Khoa 17 tuổi không dùng tính năng này (BR-49).
 */
@Component
@Profile("demo")
@Order(1)
class DemoBodyMetricSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoBodyMetricSeeder.class);

    private final JdbcTemplate jdbc;
    private final BodyApi body;
    private final Clock clock;

    DemoBodyMetricSeeder(JdbcTemplate jdbc, BodyApi body, Clock clock) {
        this.jdbc = jdbc;
        this.body = body;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seed("ha@example.com",
                fat(measured(20, "63.6", "165"), "25.1", BodyFatMethod.INBODY),
                measured(10, "63.0", "165"),
                fat(measured(2, "62.4", "165"), "24.3", BodyFatMethod.INBODY));
        seed("an@example.com", fat(measured(2, "80", "172"), "29", BodyFatMethod.INBODY));
        seed("khang@example.com", measured(12, "70", "175"));
        seed("nam@example.com", measured(40, "95", "175"));
        seed("mai@example.com", fat(measured(5, "61", "155"), "35", BodyFatMethod.VISUAL_ESTIMATE));
    }

    private void seed(String email, BodyMeasurement... measurements) {
        List<Long> found = jdbc.queryForList("""
                SELECT m.id FROM member m JOIN app_user u ON u.id = m.user_id WHERE u.email = ?""", Long.class, email);
        if (found.isEmpty() || body.hasMetrics(found.getFirst())) {
            return;
        }
        for (BodyMeasurement measurement : measurements) {
            body.recordMetric(found.getFirst(), measurement);
        }
        log.info("Đã thêm {} lần đo demo cho {}", measurements.length, email);
    }

    private BodyMeasurement measured(int daysAgo, String weightKg, String heightCm) {
        return BodyMeasurement.of(
                LocalDate.now(clock).minusDays(daysAgo).atTime(LocalTime.of(18, 30)).atZone(clock.getZone()).toInstant(),
                new BigDecimal(weightKg), new BigDecimal(heightCm));
    }

    private static BodyMeasurement fat(BodyMeasurement measurement, String percent, BodyFatMethod method) {
        return measurement.withBodyFat(new BigDecimal(percent), method);
    }
}

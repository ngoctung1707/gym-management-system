package com.gym.job.infrastructure;

import com.gym.body.BodyApi;
import com.gym.plan.PlanApi;
import com.gym.plan.PlanSetup;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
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
 * Hồ sơ và kế hoạch tập của các nhân vật demo, soạn qua service thật bằng bộ quy tắc, không gọi AI. Chạy sau
 * {@link DemoBodyMetricSeeder}. Người đã có hồ sơ thì bỏ qua, nên CSDL demo tạo từ trước cũng được bổ sung.
 *
 * <p>Đỗ Mai và Ngô Bình cố ý không có, để trình diễn việc tạo kế hoạch.
 */
@Component
@Profile("demo")
@Order(2)
class DemoPlanSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoPlanSeeder.class);

    private final JdbcTemplate jdbc;
    private final BodyApi body;
    private final PlanApi plans;
    private final Clock clock;

    DemoPlanSeeder(JdbcTemplate jdbc, BodyApi body, PlanApi plans, Clock clock) {
        this.jdbc = jdbc;
        this.body = body;
        this.plans = plans;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        LocalDate start = LocalDate.now(clock)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(3);
        seed("ha@example.com", "FAT_LOSS", "BEGINNER", "FULL_BODY", 3, Set.of(), start);
        seed("an@example.com", "RECOMPOSITION", "BEGINNER", "FULL_BODY", 3, Set.of("SHOULDER"), null);
        seed("khang@example.com", "MUSCLE_GAIN", "INTERMEDIATE", "UPPER_LOWER", 4, Set.of(), start);
        seed("nam@example.com", "FAT_LOSS", "BEGINNER", "FULL_BODY", 2, Set.of(), start);
    }

    /** @param start ngày kế hoạch bắt đầu; {@code null} thì chờ PT duyệt */
    private void seed(String email, String goal, String level, String split, int days,
            Set<String> injuredRegions, LocalDate start) {
        List<Long> found = jdbc.queryForList("""
                SELECT m.id FROM member m JOIN app_user u ON u.id = m.user_id
                WHERE u.email = ? AND EXISTS (SELECT 1 FROM membership s WHERE s.member_id = m.id AND s.status = 'ACTIVE')
                """, Long.class, email);
        if (found.isEmpty() || !body.hasMetrics(found.getFirst()) || plans.hasTrainingProfile(found.getFirst())) {
            return;
        }
        long memberId = found.getFirst();
        plans.prepare(memberId, new PlanSetup(
                goal, level, split, usualDays(memberId, days, split.equals("FULL_BODY")), 60, injuredRegions, start));
        log.info("Đã thêm kế hoạch tập demo cho {}", email);
    }

    /**
     * Các thứ hay đến phòng tập nhất, để kế hoạch khớp với lịch sử vào cửa.
     *
     * @param apart hai buổi liền ngày trùng nhóm cơ nên phải cách nhau (BR-22), tính cả Chủ nhật với thứ Hai
     */
    private Set<Integer> usualDays(long memberId, int count, boolean apart) {
        Map<Integer, Integer> visits = new HashMap<>();
        jdbc.query("""
                SELECT extract(isodow FROM business_date)::int, count(*)::int FROM check_in WHERE member_id = ?
                GROUP BY 1""", row -> {
            visits.put(row.getInt(1), row.getInt(2));
        }, memberId);
        Set<Integer> best = null;
        int most = -1;
        for (int chosen = 1; chosen < 1 << 7; chosen++) {
            int bits = chosen;
            Set<Integer> days = IntStream.rangeClosed(1, 7).filter(day -> (bits >> (day - 1) & 1) == 1)
                    .boxed().collect(Collectors.toSet());
            int total = days.stream().mapToInt(day -> visits.getOrDefault(day, 0)).sum();
            if (days.size() == count && total > most
                    && !(apart && days.stream().anyMatch(day -> days.contains(day % 7 + 1)))) {
                best = days;
                most = total;
            }
        }
        return best;
    }
}

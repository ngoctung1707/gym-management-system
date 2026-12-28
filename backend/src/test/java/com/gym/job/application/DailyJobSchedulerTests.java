package com.gym.job.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.AdjustableClock;
import com.gym.TestcontainersConfiguration;
import com.gym.job.domain.JobName;
import com.gym.job.domain.JobRunRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** Chạy bù trên PostgreSQL thật, giờ do kiểm thử đặt. 28/12/2026 là thứ Hai. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DailyJobSchedulerTests {

    @Autowired
    private JobRunRepository runs;

    @Autowired
    private JdbcTemplate jdbc;

    private final AdjustableClock clock = new AdjustableClock("2026-12-26T23:30:00");
    private final FakeJob rollover = new FakeJob(JobName.MEMBERSHIP_ROLLOVER);
    private final FakeJob weekly = new FakeJob(JobName.WEEKLY_CYCLE);
    private final FakeJob closeDay = new FakeJob(JobName.CLOSE_DAY);
    private final FakeJob reconcile = new FakeJob(JobName.RECONCILE_PAYMENTS);
    private final List<String> order = new ArrayList<>();

    private DailyJobScheduler scheduler;

    @BeforeEach
    void setUp() {
        for (FakeJob job : List.of(rollover, weekly, closeDay)) {
            job.behavior = date -> {
                order.add(job.name().code() + " " + date);
                return JobResult.succeeded(1);
            };
        }
        restart();
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM job_run");
    }

    @Test
    void mayTatNhieuNgayThiBuDungThuTuCuaMoiTacVu() {
        scheduler.runDue();
        assertThat(order).containsExactly(
                "weeklyCycle 2026-12-21", "membershipRollover 2026-12-26", "closeDay 2026-12-26");
        order.clear();

        clock.set("2026-12-29T08:00:00");
        restart();
        scheduler.runDue();
        scheduler.runDue();

        assertThat(order).containsExactly(
                "membershipRollover 2026-12-27", "closeDay 2026-12-27",
                "membershipRollover 2026-12-28", "weeklyCycle 2026-12-28", "closeDay 2026-12-28",
                "membershipRollover 2026-12-29");
        assertThat(reconcile.dates).isEmpty();
    }

    /** Backend chạy liên tục, hoặc máy ngủ qua giờ hẹn mà không khởi động lại. */
    @Test
    void denGioThiTuChayMotLan() {
        scheduler.runDue();
        order.clear();

        clock.set("2026-12-27T22:59:59");
        scheduler.runDue();
        assertThat(order).containsExactly("membershipRollover 2026-12-27");

        clock.set("2026-12-27T23:00:00");
        scheduler.runDue();
        scheduler.runDue();
        assertThat(order).containsExactly("membershipRollover 2026-12-27", "closeDay 2026-12-27");
    }

    @Test
    void ngayLoiChanNgaySauCuaCungTacVuChoToiKhiChayLaiDuoc() {
        scheduler.runDue();
        closeDay.dates.clear();
        failOn("2026-12-27");

        clock.set("2026-12-29T23:30:00");
        scheduler.runDue();

        assertThat(closeDay.dates).isEqualTo(dates("2026-12-27"));
        assertThat(statuses()).containsExactly("2026-12-26 SUCCEEDED", "2026-12-27 FAILED");
        // Tác vụ khác không bị chặn.
        assertThat(rollover.dates).endsWith(LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 29));

        // Chưa đủ 15 phút thì chưa thử lại, và cũng không nhảy sang ngày sau.
        clock.advance(DailyJobScheduler.RETRY_AFTER.minusSeconds(1));
        scheduler.runDue();
        assertThat(closeDay.dates).hasSize(1);

        // Vẫn lỗi: tiếp tục chặn.
        clock.advance(Duration.ofSeconds(1));
        scheduler.runDue();
        assertThat(closeDay.dates).isEqualTo(dates("2026-12-27", "2026-12-27"));

        // Khởi động lại thì thử ngay; được rồi mới tới các ngày sau.
        closeDay.behavior = date -> JobResult.succeeded(1);
        restart();
        scheduler.runDue();
        assertThat(closeDay.dates)
                .isEqualTo(dates("2026-12-27", "2026-12-27", "2026-12-27", "2026-12-28", "2026-12-29"));
        assertThat(statuses()).containsExactly(
                "2026-12-26 SUCCEEDED", "2026-12-27 SUCCEEDED", "2026-12-28 SUCCEEDED", "2026-12-29 SUCCEEDED");
    }

    @Test
    void loiMotPhanKhongChanVaKhongTuChayLai() {
        closeDay.behavior = date -> new JobResult(1, List.of(5L));
        scheduler.runDue();
        clock.set("2026-12-27T23:30:00");
        restart();
        scheduler.runDue();

        assertThat(closeDay.dates).isEqualTo(dates("2026-12-26", "2026-12-27"));
        assertThat(statuses()).containsExactly("2026-12-26 PARTIAL", "2026-12-27 PARTIAL");
    }

    @Test
    void biTatGiuaChungThiChayLaiNgayDoTruoc() {
        insert("2026-12-25", "RUNNING");

        scheduler.runDue();

        assertThat(closeDay.dates).isEqualTo(dates("2026-12-25", "2026-12-26"));
        assertThat(statuses()).containsExactly("2026-12-25 SUCCEEDED", "2026-12-26 SUCCEEDED");
    }

    /** Dữ liệu còn lại từ lúc tua giờ demo tới tương lai trên cùng CSDL. */
    @Test
    void ngayTuongLaiKhongLamBoSotNgayHienTai() {
        insert("2026-12-24", "SUCCEEDED");
        insert("2030-01-01", "SUCCEEDED");
        insert("2030-01-02", "FAILED");

        scheduler.runDue();

        assertThat(closeDay.dates).isEqualTo(dates("2026-12-25", "2026-12-26"));
    }

    private void restart() {
        scheduler = new DailyJobScheduler(
                new JobRunner(List.of(closeDay, reconcile, weekly, rollover), runs, clock), runs, clock, null);
    }

    private void failOn(String date) {
        closeDay.behavior = day -> {
            if (day.equals(LocalDate.parse(date))) {
                throw new IllegalStateException("hỏng");
            }
            return JobResult.succeeded(1);
        };
    }

    private void insert(String date, String status) {
        jdbc.update("""
                INSERT INTO job_run(job_name, business_date, status, started_at)
                VALUES ('closeDay', ?, ?, '2026-12-26T23:29:00+07:00')""", LocalDate.parse(date), status);
    }

    private List<String> statuses() {
        return jdbc.queryForList("""
                SELECT business_date || ' ' || status FROM job_run WHERE job_name = 'closeDay'
                ORDER BY business_date""", String.class);
    }

    private static List<LocalDate> dates(String... texts) {
        return Stream.of(texts).map(LocalDate::parse).toList();
    }
}

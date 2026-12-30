package com.gym.job.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gym.AdjustableClock;
import com.gym.TestcontainersConfiguration;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.job.domain.JobName;
import com.gym.job.domain.JobRunRepository;
import com.gym.job.domain.JobStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class JobRunnerTests {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 28);

    /** Không để lịch chạy bù thật ghi {@code job_run} chen vào giữa kiểm thử. */
    @MockitoBean
    private TaskScheduler taskScheduler;

    @Autowired
    private JobRunRepository runs;

    @Autowired
    private JdbcTemplate jdbc;

    private final AdjustableClock clock = new AdjustableClock("2026-12-28T23:00:00");
    private final FakeJob closeDay = new FakeJob(JobName.CLOSE_DAY);
    private final FakeJob reconcile = new FakeJob(JobName.RECONCILE_PAYMENTS);

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM job_run");
    }

    @Test
    void ghiKetQuaTheoGioCuaClock() {
        closeDay.behavior = date -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            assertThat(rows()).singleElement().satisfies(row -> assertThat(row).containsEntry("status", "RUNNING"));
            return JobResult.succeeded(12);
        };

        JobRunView view = runner().run(JobName.CLOSE_DAY, DAY);

        assertThat(view).isEqualTo(new JobRunView("closeDay", DAY, JobStatus.SUCCEEDED, 12, 0, clock.instant()));
        assertThat(rows()).singleElement().satisfies(row -> assertThat(row)
                .containsEntry("status", "SUCCEEDED").containsEntry("processed_count", 12));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM job_run WHERE started_at = ? AND finished_at = ?",
                Integer.class, clock.instant().atZone(clock.getZone()).toOffsetDateTime(),
                clock.instant().atZone(clock.getZone()).toOffsetDateTime())).isOne();
    }

    /** Chạy lại, kể cả sau khi lỗi, cập nhật chính dòng cũ và xóa số liệu cũ. */
    @Test
    void chayLaiCapNhatChinhDongCu() {
        closeDay.behavior = date -> new JobResult(5, List.of(7L, 9L));
        runner().run(JobName.CLOSE_DAY, DAY);
        Object id = rows().getFirst().get("id");

        closeDay.behavior = date -> {
            throw new IllegalStateException("hỏng");
        };
        assertThat(runner().runOnDemand("closeDay", DAY))
                .isEqualTo(new JobRunView("closeDay", DAY, JobStatus.FAILED, 0, 0, clock.instant()));

        closeDay.behavior = date -> JobResult.succeeded(8);
        assertThat(runner().runOnDemand("closeDay", DAY).status()).isEqualTo(JobStatus.SUCCEEDED);

        assertThat(rows()).singleElement().satisfies(row -> assertThat(row)
                .containsEntry("id", id).containsEntry("status", "SUCCEEDED")
                .containsEntry("processed_count", 8).containsEntry("failed_count", 0));
    }

    /** Backend bị tắt giữa chừng: dòng RUNNING không có ai chạy. */
    @Test
    void dongRunningConSotThiChayLaiDuoc() {
        jdbc.update("INSERT INTO job_run(job_name, business_date, status) VALUES ('closeDay', ?, 'RUNNING')", DAY);

        assertThat(runner().runOnDemand("closeDay", DAY).status()).isEqualTo(JobStatus.SUCCEEDED);

        assertThat(rows()).hasSize(1);
    }

    @Test
    void loiMotPhanGhiMaHoiVienVaTraceId(CapturedOutput output) {
        closeDay.behavior = date -> new JobResult(3, List.of(41L, 57L));

        JobRunView view = runner().run(JobName.CLOSE_DAY, DAY);

        assertThat(view.status()).isEqualTo(JobStatus.PARTIAL);
        assertThat(view.failedCount()).isEqualTo(2);
        assertThat(output.getOut().lines().filter(line -> line.contains("[41, 57]")))
                .singleElement().asString()
                .contains("ERROR", "closeDay", "2026-12-28")
                .containsPattern("\\[[0-9a-f]{32}\\]");
    }

    @Test
    void tacVuChayLapKhongGhiJobRunNhungGhiLogError(CapturedOutput output) {
        assertThat(runner().run(JobName.RECONCILE_PAYMENTS, DAY).status()).isEqualTo(JobStatus.SUCCEEDED);
        reconcile.behavior = date -> {
            throw new IllegalStateException("cổng không trả lời");
        };
        assertThat(runner().run(JobName.RECONCILE_PAYMENTS, DAY).status()).isEqualTo(JobStatus.FAILED);

        assertThat(rows()).isEmpty();
        assertThat(output.getOut().lines().filter(line -> line.contains("ERROR")))
                .singleElement().asString()
                .contains("reconcilePayments")
                .containsPattern("\\[[0-9a-f]{32}\\]");
        assertThat(output).contains("cổng không trả lời");
    }

    @Test
    void tenLaHoacChuaHienThucTraJobUnknown() {
        for (String name : List.of("khongCo", "membershipRollover", "CLOSE_DAY", "")) {
            assertThatThrownBy(() -> runner().runOnDemand(name, DAY))
                    .isInstanceOfSatisfying(BusinessException.class,
                            e -> assertThat(e.code()).isEqualTo(ErrorCode.JOB_UNKNOWN));
        }
        assertThat(rows()).isEmpty();
    }

    @Test
    void cungNgayDangChayThiTraRunningKhongChayChong() throws Exception {
        JobRunner runner = runner();
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        closeDay.behavior = date -> {
            entered.countDown();
            await(release);
            return JobResult.succeeded(1);
        };
        CompletableFuture<JobRunView> first =
                CompletableFuture.supplyAsync(() -> runner.runOnDemand("closeDay", DAY));
        await(entered);

        assertThat(runner.runOnDemand("closeDay", DAY))
                .isEqualTo(new JobRunView("closeDay", DAY, JobStatus.RUNNING, 0, 0, null));

        release.countDown();
        assertThat(first.get(10, TimeUnit.SECONDS).status()).isEqualTo(JobStatus.SUCCEEDED);
        assertThat(closeDay.dates).containsExactly(DAY);
        assertThat(rows()).hasSize(1);
        assertThat(runner.runOnDemand("closeDay", DAY).status()).isEqualTo(JobStatus.SUCCEEDED);
    }

    @Test
    void haiNgayKhacNhauCuaCungTacVuChayLanLuot() {
        JobRunner runner = runner();
        AtomicInteger running = new AtomicInteger();
        AtomicInteger most = new AtomicInteger();
        closeDay.behavior = date -> {
            most.accumulateAndGet(running.incrementAndGet(), Math::max);
            pause();
            running.decrementAndGet();
            return JobResult.succeeded(1);
        };

        List<CompletableFuture<JobRunView>> all = List.of(0, 1, 2, 3).stream()
                .map(n -> CompletableFuture.supplyAsync(() -> runner.runOnDemand("closeDay", DAY.minusDays(n))))
                .toList();

        assertThat(all).allSatisfy(run ->
                assertThat(run.get(10, TimeUnit.SECONDS).status()).isEqualTo(JobStatus.SUCCEEDED));
        assertThat(most).hasValue(1);
        assertThat(rows()).hasSize(4);
    }

    private JobRunner runner;

    private JobRunner runner() {
        if (runner == null) {
            runner = new JobRunner(List.of(closeDay, reconcile), runs, clock);
        }
        return runner;
    }

    private List<Map<String, Object>> rows() {
        return jdbc.queryForList("SELECT * FROM job_run ORDER BY business_date");
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void pause() {
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}

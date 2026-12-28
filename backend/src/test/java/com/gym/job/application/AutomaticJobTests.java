package com.gym.job.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestcontainersConfiguration;
import com.gym.job.domain.JobName;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** Cấu hình thường, lịch chạy thật: không gọi tay {@code runDue()}. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, AutomaticJobTests.Jobs.class})
@DirtiesContext
class AutomaticJobTests {

    private static final CountDownLatch RELEASE = new CountDownLatch(1);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationAvailability availability;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private Clock clock;

    @Autowired
    private FakeJob closeDay;

    @Autowired
    private FakeJob reconcilePayments;

    @AfterAll
    static void cleanUp(@Autowired JdbcTemplate jdbc) {
        RELEASE.countDown();
        jdbc.update("DELETE FROM job_run");
    }

    /** Tác vụ chạy bù còn đang chạy mà ứng dụng đã sẵn sàng, tức là không phải chờ nó. */
    @Test
    void tuChayBuSauKhiSanSangMaKhongLamChamHealth() throws Exception {
        LocalDate due = JobName.CLOSE_DAY.daily().latestDue(LocalDateTime.now(clock));
        await().atMost(Duration.ofSeconds(10)).until(() -> !closeDay.dates.isEmpty());

        assertThat(statusOf(due)).isEqualTo("RUNNING");
        assertThat(availability.getReadinessState()).isEqualTo(ReadinessState.ACCEPTING_TRAFFIC);
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        // Tác vụ chạy lặp có luồng riêng, không chờ phần chạy bù.
        await().atMost(Duration.ofSeconds(10)).until(() -> !reconcilePayments.dates.isEmpty());

        RELEASE.countDown();
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(statusOf(due)).isEqualTo("SUCCEEDED"));
        assertThat(closeDay.dates).containsExactly(due);
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM job_run WHERE job_name = 'closeDay'", Integer.class)).isOne();
    }

    private String statusOf(LocalDate date) {
        return jdbc.queryForObject(
                "SELECT status FROM job_run WHERE job_name = 'closeDay' AND business_date = ?", String.class, date);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Jobs {

        @Bean
        FakeJob closeDay() {
            FakeJob job = new FakeJob(JobName.CLOSE_DAY);
            job.behavior = date -> {
                try {
                    RELEASE.await(60, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    throw new IllegalStateException(e);
                }
                return JobResult.succeeded(1);
            };
            return job;
        }

        @Bean
        FakeJob reconcilePayments() {
            return new FakeJob(JobName.RECONCILE_PAYMENTS);
        }
    }
}

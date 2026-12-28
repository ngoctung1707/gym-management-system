package com.gym.job.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.TestcontainersConfiguration;
import com.gym.job.application.FakeJob;
import com.gym.job.application.JobResult;
import com.gym.job.domain.JobName;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** {@code runDemoJob} khi đã có tác vụ. */
@SpringBootTest
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, DemoJobTests.Jobs.class})
@DirtiesContext
class DemoJobTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext context;

    @Autowired
    private FakeJob closeDay;

    @Autowired
    private FakeJob weeklyCycle;

    @Autowired
    private FakeJob appointmentTick;

    private TestAccounts accounts;

    @BeforeEach
    void setUp() {
        accounts = new TestAccounts(jdbc);
        accounts.create("ADMIN", "admin@job.test");
        accounts.create("MEMBER", "member@job.test");
        accounts.create("TRAINER", "trainer@job.test");
    }

    @AfterEach
    void cleanUp() {
        accounts.deleteAll();
        jdbc.update("DELETE FROM job_run");
        closeDay.behavior = date -> JobResult.succeeded(1);
        closeDay.dates.clear();
        weeklyCycle.dates.clear();
    }

    @Test
    void chayTayTraJobRunVaChayLaiKhongTaoDongMoi() throws Exception {
        closeDay.behavior = date -> new JobResult(4, List.of(9L));

        String body = run("closeDay", "2030-01-01").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<Map<String, Object>>read(body, "$"))
                .containsOnlyKeys("jobName", "businessDate", "status", "processedCount", "failedCount", "finishedAt")
                .containsEntry("jobName", "closeDay").containsEntry("businessDate", "2030-01-01")
                .containsEntry("status", "PARTIAL")
                .containsEntry("processedCount", 4).containsEntry("failedCount", 1);
        assertThat(JsonPath.<String>read(body, "$.finishedAt")).endsWith("+07:00");

        closeDay.behavior = date -> JobResult.succeeded(5);
        run("closeDay", "2030-01-01").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCEEDED"));
        assertThat(closeDay.dates).containsExactly(LocalDate.of(2030, 1, 1), LocalDate.of(2030, 1, 1));
        assertThat(jobRuns()).isOne();
    }

    @Test
    void tacVuLoiVanTra200KemFailed() throws Exception {
        closeDay.behavior = date -> {
            throw new IllegalStateException("bí mật nội bộ");
        };

        String body = run("closeDay", "2030-01-01").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("bí mật");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1999-12-31", "2101-01-01", "+999999999-12-31"})
    void ngayNgoaiKhoangTra400(String date) throws Exception {
        assertInvalidDate(run("closeDay", date));
        assertThat(closeDay.dates).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"2000-01-01", "2100-12-31"})
    void nhanCaHaiDauCuaKhoangNam(String date) throws Exception {
        run("closeDay", date).andExpect(status().isOk());
    }

    /** 31/12/2029 là thứ Hai. */
    @Test
    void tacVuTuanChiNhanThuHai() throws Exception {
        assertInvalidDate(run("weeklyCycle", "2030-01-01"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Tác vụ này chỉ chạy cho ngày thứ Hai"));
        run("weeklyCycle", "2029-12-31").andExpect(status().isOk());
        assertThat(weeklyCycle.dates).containsExactly(LocalDate.of(2029, 12, 31));
    }

    @Test
    void chiAdminChayDuoc() throws Exception {
        for (String email : List.of("member@job.test", "trainer@job.test")) {
            run(email, "closeDay", "2030-01-01").andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
        mockMvc.perform(post("/api/demo/jobs/closeDay/run").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessDate\": \"2030-01-01\"}"))
                .andExpect(status().isUnauthorized());
        assertThat(closeDay.dates).isEmpty();
    }

    /** Tác vụ chạy lặp đã tự chạy, nên lịch đang hoạt động; tác vụ theo ngày thì không. */
    @Test
    void demoKhongTuChayTacVuTheoNgay() {
        await().atMost(Duration.ofSeconds(10)).until(() -> !appointmentTick.dates.isEmpty());

        assertThat(context.containsBean("dailyJobScheduler")).isFalse();
        assertThat(closeDay.dates).isEmpty();
        assertThat(jobRuns()).isZero();
    }

    private static ResultActions assertInvalidDate(ResultActions result) throws Exception {
        return result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(1))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("businessDate"));
    }

    private int jobRuns() {
        return jdbc.queryForObject("SELECT count(*) FROM job_run", Integer.class);
    }

    private ResultActions run(String jobName, String date) throws Exception {
        return run("admin@job.test", jobName, date);
    }

    private ResultActions run(String email, String jobName, String date) throws Exception {
        return mockMvc.perform(post("/api/demo/jobs/{jobName}/run", jobName)
                .header("Authorization", accounts.bearer(mockMvc, email))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"businessDate\": \"" + date + "\"}"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Jobs {

        @Bean
        FakeJob closeDay() {
            return new FakeJob(JobName.CLOSE_DAY);
        }

        @Bean
        FakeJob weeklyCycle() {
            return new FakeJob(JobName.WEEKLY_CYCLE);
        }

        @Bean
        FakeJob appointmentTick() {
            return new FakeJob(JobName.APPOINTMENT_TICK);
        }
    }
}

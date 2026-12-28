package com.gym;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.config.AuditService;
import com.gym.config.GymCalendar;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Bật cấu hình demo: đổi giờ qua API, mọi nơi thấy giờ mới. */
@SpringBootTest
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class DemoProfileTests {

    /** 00:30 ở Việt Nam, còn là ngày hôm trước theo UTC. */
    private static final String SIMULATED = "2030-01-01T00:30:00+07:00";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private Clock clock;

    @Autowired
    private GymCalendar calendar;

    @Autowired
    private AuditService audit;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext context;

    @Autowired
    private EntityManager entityManager;

    private String admin;

    @BeforeEach
    void loginAsAdmin() throws Exception {
        TestAccounts accounts = new TestAccounts(jdbc);
        accounts.create("ADMIN", "admin@demo.test");
        admin = accounts.bearer(mockMvc, "admin@demo.test");
    }

    @AfterEach
    void backToRealTime() throws Exception {
        setClock("null").andExpect(status().isOk());
    }

    @Test
    void chiCoMotBeanClockGioVietNam() {
        assertThat(context.getBeansOfType(Clock.class)).hasSize(1);
        assertThat(clock.getZone().getId()).isEqualTo("Asia/Ho_Chi_Minh");
    }

    @Test
    void doiNgayQuaApiMoiNoiThayNgayMoi() throws Exception {
        jdbc.update("INSERT INTO gym_closure(closed_on, reason) VALUES ('2030-01-01', 'Tết Dương lịch')");
        assertThat(calendar.isClosed(calendar.today())).isFalse();

        setClock('"' + SIMULATED + '"').andExpect(status().isOk());
        audit.record(null, "KIEM_THU", "Clock", null, null);

        assertThat(calendar.today()).isEqualTo("2030-01-01");
        assertThat(calendar.isClosed(calendar.today())).isTrue();
        Instant createdAt = jdbc.queryForObject(
                "SELECT created_at FROM audit_log WHERE action = 'KIEM_THU'", OffsetDateTime.class).toInstant();
        assertThat(createdAt).isCloseTo(OffsetDateTime.parse(SIMULATED).toInstant(), within(1, ChronoUnit.MINUTES));
    }

    @Test
    void phanHoiDungMauVaGioGiaLapChayTiep() throws Exception {
        String first = setClock('"' + SIMULATED + '"')
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overridden").value(true))
                .andReturn().getResponse().getContentAsString();
        Thread.sleep(20);
        String second = mockMvc.perform(get("/api/demo/clock").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overridden").value(true))
                .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<Map<String, Object>>read(first, "$")).containsOnlyKeys("now", "overridden");
        assertThat(JsonPath.<String>read(first, "$.now")).startsWith("2030-01-01T00:3").endsWith("+07:00");
        assertThat(Duration.between(nowOf(first), nowOf(second))).isBetween(Duration.ofMillis(15), Duration.ofMinutes(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"now\": null}", "{}"})
    void guiNullHoacBoTrongVeGioThat(String body) throws Exception {
        setClock('"' + SIMULATED + '"').andExpect(status().isOk());

        String response = putClock(body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overridden").value(false))
                .andReturn().getResponse().getContentAsString();

        assertThat(nowOf(response).toInstant()).isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
        assertThat(clock.instant()).isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
    }

    /** Đồng hồ giữ nguyên cả khi đang theo giờ thật lẫn khi đang giả lập. */
    @ParameterizedTest
    @ValueSource(strings = {
        "\"2030-01-01T00:30:00\"", "\"2030-01-01\"", "\"mai\"",
        "\"\"", "\" \"", "1893456000", "1893456000.5", "\"1893456000\"", "true", "[]",
        "\"1999-12-31T23:59:59+07:00\"", "\"2101-01-01T00:00:00+07:00\"",
        "\"+300000-01-01T00:00:00Z\"", "\"+999999999-12-31T23:59:59Z\""
    })
    void gioKhongHopLeTra400VaDongHoGiuNguyen(String now) throws Exception {
        assertRejected(now);
        assertThat(clock.instant()).isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
        mockMvc.perform(get("/api/demo/clock").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overridden").value(false));

        setClock('"' + SIMULATED + '"').andExpect(status().isOk());

        assertRejected(now);
        assertThat(clock.instant())
                .isCloseTo(OffsetDateTime.parse(SIMULATED).toInstant(), within(1, ChronoUnit.MINUTES));
        mockMvc.perform(get("/api/demo/clock").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overridden").value(true));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2000-01-01T00:00:00+07:00", "2100-12-31T23:59:00+07:00"})
    void nhanCaHaiDauCuaKhoangNam(String now) throws Exception {
        setClock('"' + now + '"').andExpect(status().isOk());

        assertThat(clock.instant()).isCloseTo(OffsetDateTime.parse(now).toInstant(), within(1, ChronoUnit.MINUTES));
    }

    /** Tên hợp lệ mà chưa hiện thực cũng coi như chưa có; việc nào làm tác vụ thì bỏ tên đó khỏi danh sách. */
    @ParameterizedTest
    @ValueSource(strings = {
        "expirePendingPayments", "reconcilePayments", "appointmentTick", "membershipRollover", "weeklyCycle",
        "closeDay", "khongCo"
    })
    void tacVuChuaHienThucTraJobUnknown(String jobName) throws Exception {
        runJob(jobName, "{\"businessDate\": \"2030-01-01\"}")
                .andExpect(status().isNotFound())
                .andExpect(content().contentType("application/problem+json"))
                .andExpect(jsonPath("$.code").value("JOB_UNKNOWN"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"businessDate\": null}", "{\"businessDate\": \"01/01/2030\"}"})
    void ngayNghiepVuThieuHoacSaiTra400(String body) throws Exception {
        runJob("closeDay", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("businessDate"));
    }

    /** Phiên tính theo giờ thật: tua tới quá 30 ngày hay lùi về quá khứ thì Admin vẫn đăng nhập. */
    @ParameterizedTest
    @ValueSource(strings = {"2100-12-31T23:59:00+07:00", "2000-01-01T00:00:00+07:00"})
    void tuaGioKhongLamMatPhien(String now) throws Exception {
        String refreshToken = new TestAccounts(jdbc).login(mockMvc, "admin@demo.test").refreshToken();
        setClock('"' + now + '"').andExpect(status().isOk());

        mockMvc.perform(get("/api/me").header("Authorization", admin)).andExpect(status().isOk());
        String response = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(OffsetDateTime.parse(JsonPath.read(response, "$.accessTokenExpiresAt")).toInstant())
                .isCloseTo(Instant.now().plus(15, ChronoUnit.MINUTES), within(1, ChronoUnit.MINUTES));
        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + JsonPath.read(response, "$.accessToken")))
                .andExpect(status().isOk());

        new TestAccounts(jdbc).login(mockMvc, "admin@demo.test");
        entityManager.flush();
        assertThat(jdbc.queryForObject(
                        "SELECT last_login_at FROM app_user WHERE email = 'admin@demo.test'", OffsetDateTime.class).toInstant())
                .isCloseTo(OffsetDateTime.parse(now).toInstant(), within(1, ChronoUnit.MINUTES));
    }

    private void assertRejected(String now) throws Exception {
        setClock(now)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(1))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("now"));
    }

    private static OffsetDateTime nowOf(String response) {
        return OffsetDateTime.parse(JsonPath.read(response, "$.now"));
    }

    private ResultActions setClock(String now) throws Exception {
        return putClock("{\"now\": " + now + "}");
    }

    private ResultActions putClock(String body) throws Exception {
        return mockMvc.perform(put("/api/demo/clock").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions runJob(String jobName, String body) throws Exception {
        return mockMvc.perform(post("/api/demo/jobs/{jobName}/run", jobName).header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}

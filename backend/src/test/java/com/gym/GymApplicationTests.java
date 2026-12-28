package com.gym;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Ứng dụng đầy đủ trên PostgreSQL thật, không có Face Service, không có khóa của VNPay, Gemini và email. */
@SpringBootTest(properties = {
    "gym.face-service.url=http://127.0.0.1:1",
    "gym.vnpay.tmn-code=", "gym.vnpay.hash-secret=", "gym.vnpay.return-url="
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class GymApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private PostgreSQLContainer postgres;

    @Test
    void healthBaoUpKemTrangThaiCsdl() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.db.status").value("UP"))
                .andExpect(jsonPath("$.components.db.details").doesNotExist())
                .andExpect(jsonPath("$.components.mail").doesNotExist());
    }

    /** Trỏ vào cổng không ai nghe: Face Service hỏng không được kéo trạng thái chung theo (01 mục 12). */
    @Test
    void faceServiceHongThiHealthChungVanUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.faceService.status").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.components.faceService.details").doesNotExist());
    }

    @Test
    void khongMoEndpointActuatorKhac() throws Exception {
        mockMvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
        mockMvc.perform(get("/actuator/beans")).andExpect(status().isNotFound());
    }

    @Test
    void flywayChayDuBaFileTheoThuTu() {
        assertThat(jdbc.queryForList(
                        "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank", String.class))
                .startsWith("1", "2", "3");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE NOT success", Integer.class))
                .isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM role", Integer.class)).isEqualTo(3);
    }

    @Test
    void dungCungAnhPostgresVoiDockerCompose() {
        assertThat(postgres.getDockerImageName())
                .isEqualTo(TestcontainersConfiguration.composeImage())
                .startsWith("pgvector/pgvector:");
    }

    @Test
    void hibernateChiSoKhopLuocDo() {
        assertThat(entityManagerFactory.getProperties()).containsEntry("hibernate.hbm2ddl.auto", "validate");
    }

    @Test
    void duongDanKhongCoTra404DungMau() throws Exception {
        mockMvc.perform(get("/api/khong-co"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType("application/problem+json"))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}

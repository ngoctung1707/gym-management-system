package com.gym.identity.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.AdjustableRealTime;
import com.gym.RecordingEmailSender;
import com.gym.TestAccounts;
import com.gym.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Phần chung của kiểm thử xác thực; mọi lớp con dùng chung một context.
 *
 * <p>Không dùng {@code @Transactional}: mỗi yêu cầu phải có transaction riêng như khi chạy thật, nên dữ liệu được lưu
 * thật và phải tự dọn.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({
    TestcontainersConfiguration.class,
    AdjustableRealTime.Configuration.class,
    RecordingEmailSender.Configuration.class
})
abstract class AuthApiTests {

    static final String PASSWORD = TestAccounts.PASSWORD;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    AdjustableRealTime realTime;

    @Autowired
    RecordingEmailSender emails;

    TestAccounts accounts;

    @BeforeEach
    void setUp() {
        accounts = new TestAccounts(jdbc);
    }

    @AfterEach
    void cleanUp() {
        realTime.reset();
        emails.reset();
        jdbc.update("DELETE FROM otp_code");
        accounts.deleteAll();
    }

    static MockHttpServletRequestBuilder loginRequest(String identifier, String password) {
        return json(post("/api/auth/login"), Map.of("identifier", identifier, "password", password));
    }

    ResultActions login(String identifier, String password) throws Exception {
        return mockMvc.perform(loginRequest(identifier, password));
    }

    ResultActions refreshByBody(String refreshToken) throws Exception {
        return mockMvc.perform(json(post("/api/auth/refresh"), Map.of("refreshToken", refreshToken)));
    }

    ResultActions refreshByCookie(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").cookie(refreshCookie(refreshToken)));
    }

    ResultActions changePassword(String bearer, String current, String next) throws Exception {
        return mockMvc.perform(changePasswordRequest(bearer, current, next));
    }

    static MockHttpServletRequestBuilder changePasswordRequest(String bearer, String current, String next) {
        return json(post("/api/auth/password/change"), Map.of("currentPassword", current, "newPassword", next))
                .header("Authorization", bearer);
    }

    ResultActions me(String bearer) throws Exception {
        return mockMvc.perform(get("/api/me").header("Authorization", bearer));
    }

    static Cookie refreshCookie(String refreshToken) {
        return new Cookie("refresh_token", refreshToken);
    }

    static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Map<String, ?> fields) {
        return request.contentType(MediaType.APPLICATION_JSON).content(TestAccounts.json(fields));
    }

    static String read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }

    static ResultActions expectProblem(ResultActions result, int status, String code) throws Exception {
        return result.andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }
}

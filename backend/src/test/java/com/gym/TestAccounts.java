package com.gym;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

/** Tài khoản và phiên thật cho kiểm thử. */
public class TestAccounts {

    public static final String PASSWORD = "Mat-khau-1";

    /** Tài khoản do kiểm thử tạo qua API cũng dùng tên này để được dọn. */
    public static final String FULL_NAME = "Người thử";

    /** Độ khó thấp nhất để kiểm thử chạy nhanh. */
    private static final String PASSWORD_HASH = new BCryptPasswordEncoder(4).encode(PASSWORD);

    private final JdbcTemplate jdbc;

    public TestAccounts(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long create(String role, String email) {
        return create(role, email, null, "ACTIVE");
    }

    /** {@code NO_LOGIN} không có mật khẩu, đúng ràng buộc của CSDL. */
    public long create(String role, String email, String phone, String status) {
        return jdbc.queryForObject("""
                INSERT INTO app_user(role_id, full_name, email, phone, password_hash, status)
                SELECT id, ?, ?, ?, ?, ? FROM role WHERE code = ? RETURNING id""",
                Long.class, FULL_NAME, email, phone, status.equals("NO_LOGIN") ? null : PASSWORD_HASH, status, role);
    }

    /** Dọn mọi tài khoản đã tạo, kể cả tài khoản {@code @gym.test} đã đổi tên; phiên bị xóa theo. */
    public void deleteAll() {
        String mine = "SELECT id FROM app_user WHERE full_name = ? OR email LIKE '%@gym.test'";
        jdbc.update("DELETE FROM member WHERE user_id IN (" + mine + ")", FULL_NAME);
        jdbc.update("DELETE FROM trainer WHERE user_id IN (" + mine + ")", FULL_NAME);
        jdbc.update("DELETE FROM app_user WHERE id IN (" + mine + ")", FULL_NAME);
    }

    public Tokens login(MockMvc mockMvc, String identifier) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .header("X-Client-Type", "mobile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("identifier", identifier, "password", PASSWORD))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return new Tokens(JsonPath.read(body, "$.accessToken"), JsonPath.read(body, "$.refreshToken"));
    }

    /** Giá trị của header {@code Authorization}. */
    public String bearer(MockMvc mockMvc, String identifier) throws Exception {
        return login(mockMvc, identifier).bearer();
    }

    public static String json(Map<String, ?> fields) {
        return com.jayway.jsonpath.Configuration.defaultConfiguration().jsonProvider().toJson(fields);
    }

    public record Tokens(String accessToken, String refreshToken) {

        public String bearer() {
            return "Bearer " + accessToken;
        }
    }
}

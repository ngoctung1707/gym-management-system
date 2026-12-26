package com.gym.config.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.TestcontainersConfiguration;
import com.gym.config.EndpointPermission;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.OncePerRequestFilter;

/** Lỗi trên máy chủ và CSDL thật: phần MockMvc không đi qua. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import({
    TestcontainersConfiguration.class,
    ServerErrorTests.BrokenFilter.class,
    ServerErrorTests.DatabaseController.class
})
@ExtendWith(OutputCaptureExtension.class)
class ServerErrorTests {

    private static final String SECRET = "bi-mat-noi-bo";

    @LocalServerPort
    private int port;

    @Test
    void loiTrongBoLocVanDungMau() throws Exception {
        assertInternalError(call("/loi-bo-loc"));
    }

    @Test
    void loiCsdlKhongLoSqlVaKhongGhiDuLieuVaoLog(CapturedOutput output) throws Exception {
        assertInternalError(call("/loi-csdl"));

        assertThat(output).contains("ck_app_user_credentials").doesNotContain("Failing row contains");
    }

    private static void assertInternalError(HttpResponse<String> response) {
        assertThat(response.statusCode()).isEqualTo(500);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("INTERNAL_ERROR");
        assertThat((String) JsonPath.read(response.body(), "$.traceId")).matches("[0-9a-f]{32}");
        assertThat(response.body()).doesNotContain(SECRET, "app_user", "INSERT", "Exception");
    }

    private HttpResponse<String> call(String path) throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }

    @Component
    static class BrokenFilter extends OncePerRequestFilter {

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws java.io.IOException, jakarta.servlet.ServletException {
            if (request.getRequestURI().equals("/loi-bo-loc")) {
                throw new IllegalStateException(SECRET);
            }
            chain.doFilter(request, response);
        }
    }

    @RestController
    static class DatabaseController {

        private final JdbcTemplate jdbc;

        DatabaseController(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
        }

        /** Vi phạm ck_app_user_credentials: tài khoản đăng nhập được mà không có mật khẩu. */
        @GetMapping("/loi-csdl")
        @EndpointPermission(EndpointPermission.PUBLIC)
        void violate() {
            jdbc.update("INSERT INTO app_user(role_id, full_name, status) VALUES (1, ?, 'ACTIVE')", SECRET);
        }
    }
}

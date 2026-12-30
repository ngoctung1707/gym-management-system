package com.gym.profile.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

/** Gọi qua HTTP thật tới một máy chủ giả trên cổng ngẫu nhiên. */
class FaceServiceHealthIndicatorTests {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void upKhiFaceServiceSanSang() throws IOException {
        Health health = check(startServer(200, "{\"status\":\"UP\",\"modelName\":\"x\"}"));

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "500 | {\"status\":\"UP\"}", "404 | {}", "200 | {}", "200 | {\"status\":\"DOWN\"}", "200 | khong phai json"
    })
    void phanHoiLaThiKhongDungDuoc(int status, String body) throws IOException {
        assertThat(check(startServer(status, body)).getStatus())
                .isEqualTo(FaceServiceHealthIndicator.UNAVAILABLE);
    }

    @Test
    void khongKetNoiDuoc() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }

        assertThat(check("http://127.0.0.1:" + closedPort).getStatus())
                .isEqualTo(FaceServiceHealthIndicator.UNAVAILABLE);
    }

    /** Nhận kết nối nhưng không trả lời: phải bỏ cuộc trước hạn 3 giây của healthcheck. */
    @Test
    @Timeout(10)
    void faceServiceTreo() throws IOException {
        try (ServerSocket silent = new ServerSocket(0, 5, InetAddress.getLoopbackAddress())) {
            long started = System.nanoTime();
            Health health = check("http://127.0.0.1:" + silent.getLocalPort());

            assertThat(health.getStatus()).isEqualTo(FaceServiceHealthIndicator.UNAVAILABLE);
            assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofMillis(2500));
        }
    }

    private static Health check(String url) {
        return new FaceServiceHealthIndicator(new FaceServiceClient(url)).health();
    }

    private String startServer(int status, String body) throws IOException {
        byte[] content = body.getBytes(StandardCharsets.UTF_8);
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/health", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, content.length);
            exchange.getResponseBody().write(content);
            exchange.close();
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }
}

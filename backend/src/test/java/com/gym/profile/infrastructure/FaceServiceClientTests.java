package com.gym.profile.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gym.profile.domain.FaceAnalysis;
import com.gym.profile.domain.FaceAnalysis.Status;
import com.gym.profile.domain.FaceAnalyzer.Enrollment;
import com.gym.profile.domain.FaceServiceUnavailableException;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Hợp đồng với Face Service (01 mục 7), gọi qua HTTP thật tới một máy chủ giả. */
class FaceServiceClientTests {

    private static final byte[] IMAGE = {1, 2, 3};
    private static final String VECTOR = "[0.25" + ",0".repeat(511) + "]";

    private HttpServer server;
    private String request;

    @AfterEach
    void stopServer() {
        TransactionSynchronizationManager.setActualTransactionActive(false);
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void docKetQuaMotAnh() throws IOException {
        FaceAnalysis face = client(200, """
                {"status": "OK", "faceCount": 1, "embedding": %s, "quality": 0.7, "lowQuality": false,
                 "spoofScore": null, "modelName": "m"}""".formatted(VECTOR)).analyze(IMAGE);

        assertThat(request).isEqualTo("POST /embed application/json {\"image\":\"AQID\"}");
        assertThat(face.status()).isEqualTo(Status.OK);
        assertThat(face.faceCount()).isEqualTo(1);
        assertThat(face.lowQuality()).isFalse();
        assertThat(face.spoofScore()).isNull();
        assertThat(face.template().modelName()).isEqualTo("m");
        assertThat(face.template().quality()).isEqualTo(0.7);
        assertThat(face.template().vector()).hasSize(512).startsWith(0.25f, 0f);
        assertThat(face.toString()).doesNotContain("0.25");
    }

    @Test
    void docKetQuaDangKy() throws IOException {
        Enrollment enrollment = client(200, """
                {"images": [
                  {"status": "OK", "faceCount": 1, "embedding": %s, "quality": 0.7, "lowQuality": true, "spoofScore": 0.9},
                  {"status": "NO_FACE", "faceCount": 0, "embedding": null, "quality": null, "lowQuality": null,
                   "spoofScore": null},
                  {"status": "MULTIPLE_FACES", "faceCount": 4, "embedding": null, "quality": null, "lowQuality": null,
                   "spoofScore": null}],
                 "minSimilarity": null, "modelName": "m"}""".formatted(VECTOR))
                .analyzeEnrollment(Collections.nCopies(3, IMAGE));

        assertThat(request).isEqualTo(
                "POST /enroll-check application/json {\"images\":[\"AQID\",\"AQID\",\"AQID\"]}");
        assertThat(enrollment.minSimilarity()).isNull();
        assertThat(enrollment.images()).extracting(FaceAnalysis::status)
                .containsExactly(Status.OK, Status.NO_FACE, Status.MULTIPLE_FACES);
        assertThat(enrollment.images()).extracting(FaceAnalysis::faceCount).containsExactly(1, 0, 4);
        assertThat(enrollment.images().getFirst().lowQuality()).isTrue();
        assertThat(enrollment.images().getFirst().spoofScore()).isEqualTo(0.9);
        assertThat(enrollment.images().get(1).template()).isNull();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "500 | {\"code\":\"INTERNAL_ERROR\"} | HTTP 500",
        "400 | {\"code\":\"INVALID_REQUEST\"} | HTTP 400",
        "200 | khong phai json | phản hồi sai cấu trúc",
        "200 | {} | phản hồi sai cấu trúc",
        "200 | {\"status\":\"LA\",\"faceCount\":1,\"modelName\":\"m\"} | phản hồi sai cấu trúc",
        "200 | {\"status\":\"OK\",\"faceCount\":1,\"modelName\":\"m\"} | phản hồi sai cấu trúc",
        "200 | {\"status\":\"OK\",\"faceCount\":1,\"modelName\":\"m\",\"embedding\":[0.987]} | phản hồi sai cấu trúc"
    })
    void phanHoiHongLaKhongDungDuoc(int status, String body, String message) throws IOException {
        FaceServiceClient client = client(status, body);

        assertThatThrownBy(() -> client.analyze(IMAGE))
                .isInstanceOf(FaceServiceUnavailableException.class)
                .hasMessage(message)
                .hasNoCause();
    }

    @Test
    void khongKetNoiDuoc() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }

        assertThatThrownBy(() -> new FaceServiceClient("http://127.0.0.1:" + closedPort).analyze(IMAGE))
                .isInstanceOf(FaceServiceUnavailableException.class);
    }

    /** Nhận kết nối nhưng không trả lời. */
    @Test
    @Timeout(20)
    void faceServiceTreoThiBoCuoc() throws IOException {
        try (ServerSocket silent = new ServerSocket(0, 5, InetAddress.getLoopbackAddress())) {
            FaceServiceClient client = new FaceServiceClient("http://127.0.0.1:" + silent.getLocalPort());
            long started = System.nanoTime();

            assertThatThrownBy(() -> client.analyze(IMAGE)).isInstanceOf(FaceServiceUnavailableException.class);

            assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofMillis(6500));
        }
    }

    @Test
    void khongGoiKhiDangMoTransaction() throws IOException {
        FaceServiceClient client = client(200, "{}");
        TransactionSynchronizationManager.setActualTransactionActive(true);

        assertThatThrownBy(() -> client.analyze(IMAGE)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> client.analyzeEnrollment(List.of())).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(client::isUp).isInstanceOf(IllegalStateException.class);
        assertThat(request).isNull();
    }

    private FaceServiceClient client(int status, String body) throws IOException {
        byte[] content = body.getBytes(StandardCharsets.UTF_8);
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            request = exchange.getRequestMethod() + " " + exchange.getRequestURI() + " "
                    + exchange.getRequestHeaders().getFirst("Content-Type") + " "
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, content.length);
            exchange.getResponseBody().write(content);
            exchange.close();
        });
        server.start();
        return new FaceServiceClient("http://127.0.0.1:" + server.getAddress().getPort());
    }
}

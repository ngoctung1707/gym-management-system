package com.gym.plan.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.gym.plan.domain.AiUnavailableException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Gọi qua HTTP thật tới một máy chủ giả trên cổng ngẫu nhiên. */
@ExtendWith(OutputCaptureExtension.class)
@Timeout(30)
class GeminiClientTests {

    private static final String KEY = "khoa-gemini-gia";
    private static final Map<String, Object> SCHEMA = Map.of("type", "object");
    private static final String GOOD = """
            {"status": "completed", "steps": [
              {"type": "thought", "content": [{"type": "text", "text": "bỏ qua"}]},
              {"type": "model_output", "content": [
                {"type": "text", "text": "{\\"sessions\\":"}, {"type": "text", "text": "[1, 2]}"}]}]}""";

    private final List<JsonNode> bodies = Collections.synchronizedList(new ArrayList<>());
    private final List<HttpExchange> requests = Collections.synchronizedList(new ArrayList<>());
    private final ExecutorService threads = Executors.newCachedThreadPool();
    private HttpServer server;
    private Responder responder;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(threads);
        server.createContext("/", exchange -> {
            bodies.add(JsonMapper.shared().readTree(exchange.getRequestBody().readAllBytes()));
            requests.add(exchange);
            try (exchange) {
                responder.respond(exchange, requests.size());
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        threads.shutdownNow();
    }

    @Test
    void guiDungYeuCauVaDocJson() {
        responder = (exchange, attempt) -> respond(exchange, 200, GOOD);

        JsonNode result = client().generate("Chọn bài", "{\"goal\":\"FAT_LOSS\"}", SCHEMA);

        assertThat(result).isEqualTo(JsonMapper.shared().readTree("{\"sessions\": [1, 2]}"));
        HttpExchange request = requests.getFirst();
        assertThat(request.getRequestMethod()).isEqualTo("POST");
        assertThat(request.getRequestURI()).hasToString("/v1beta/interactions");
        assertThat(request.getRequestHeaders().getFirst("x-goog-api-key")).isEqualTo(KEY);
        assertThat(bodies).containsExactly(JsonMapper.shared().readTree("""
                {"model": "mo-hinh", "store": false, "system_instruction": "Chọn bài",
                 "input": "{\\"goal\\":\\"FAT_LOSS\\"}",
                 "response_format": {"type": "text", "mime_type": "application/json", "schema": {"type": "object"}}}"""));
    }

    @ParameterizedTest
    @ValueSource(ints = {429, 503})
    void banThiThuLaiMotLan(int status) {
        responder = (exchange, attempt) -> respond(exchange, attempt == 1 ? status : 200, attempt == 1 ? "{}" : GOOD);

        assertThat(client().generate("a", "b", SCHEMA).get("sessions").size()).isEqualTo(2);
        assertThat(requests).hasSize(2);
    }

    @Test
    void vanBanThiBaoLoi() {
        responder = (exchange, attempt) -> respond(exchange, 503, "{}");

        assertUnavailable(client()).withMessageContaining("503");
        assertThat(requests).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 403, 404, 500})
    void loiKhacThiKhongThuLai(int status) {
        responder = (exchange, attempt) -> respond(exchange, status, "{\"error\": {\"code\": \"invalid_request\"}}");

        assertUnavailable(client()).withMessageContaining(status + "").withMessageContaining("invalid_request");
        assertThat(requests).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "khong phai json", "{}", "{\"steps\": []}",
        "{\"steps\": [{\"type\": \"model_output\", \"content\": [{\"type\": \"text\", \"text\": \"{\\\"a\\\":\"}]}]}",
        "{\"steps\": [{\"type\": \"model_output\", \"content\": [{\"type\": \"text\", \"text\": \"Xin loi\"}]}]}"
    })
    void phanHoiHongHoacBiCat(String body) {
        responder = (exchange, attempt) -> respond(exchange, 200, body);

        assertUnavailable(client());
        assertThat(requests).hasSize(1);
    }

    @Test
    void khongTraLoiThiDungDungHan() throws IOException {
        try (ServerSocket silent = new ServerSocket(0, 5, InetAddress.getLoopbackAddress())) {
            assertStopsInTime(client("http://127.0.0.1:" + silent.getLocalPort(), KEY, "mo-hinh"));
        }
    }

    /** Hạn tính cho cả lần gọi, không phải cho từng lần đọc. */
    @Test
    void traNhoGiotThiVanDungDungHan() {
        responder = (exchange, attempt) -> {
            exchange.sendResponseHeaders(200, 0);
            OutputStream out = exchange.getResponseBody();
            for (int i = 0; i < 100; i++) {
                out.write(' ');
                out.flush();
                pause(100);
            }
        };

        assertStopsInTime(client());
        assertThat(requests).hasSize(1);
    }

    @Test
    void khongDeLoKhoaVaNoiDungKhiLoi(CapturedOutput output) {
        responder = (exchange, attempt) -> respond(
                exchange, 400, "{\"error\": {\"message\": \"" + KEY + "\", \"code\": \"ma " + KEY + "\"}}");

        assertThatExceptionOfType(AiUnavailableException.class)
                .isThrownBy(() -> client().generate("chi-dan-rieng", "dau-vao-rieng", SCHEMA))
                .satisfies(error -> assertThat(error).hasNoCause())
                .withMessageNotContaining(KEY);
        assertThat(output).contains("400").doesNotContain(KEY, "chi-dan-rieng", "dau-vao-rieng");
    }

    @Test
    void thieuCauHinhThiBaoDungTenBienVaKhongGoi() {
        assertUnavailable(client(url(), "", "")).withMessageContaining("GEMINI_API_KEY")
                .withMessageContaining("GEMINI_MODEL");
        assertUnavailable(client(url(), KEY, "")).withMessageNotContaining("GEMINI_API_KEY");
        assertThat(requests).isEmpty();
    }

    @Test
    void khongGoiKhiDangMoTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            assertThatIllegalStateException().isThrownBy(() -> client().generate("a", "b", SCHEMA));
        } finally {
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
        assertThat(requests).isEmpty();
    }

    private static void assertStopsInTime(GeminiClient client) {
        long started = System.nanoTime();
        assertUnavailable(client);
        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(4));
    }

    private static org.assertj.core.api.ThrowableAssertAlternative<AiUnavailableException> assertUnavailable(
            GeminiClient client) {
        return assertThatExceptionOfType(AiUnavailableException.class)
                .isThrownBy(() -> client.generate("a", "b", SCHEMA));
    }

    private GeminiClient client() {
        return client(url(), KEY, "mo-hinh");
    }

    private static GeminiClient client(String url, String key, String model) {
        return new GeminiClient(url, key, model, Duration.ofSeconds(1), () -> Duration.ofMillis(10));
    }

    private String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] content = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, content.length == 0 ? -1 : content.length);
        exchange.getResponseBody().write(content);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private interface Responder {

        void respond(HttpExchange exchange, int attempt) throws IOException;
    }
}

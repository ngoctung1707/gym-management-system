package com.gym.plan.infrastructure;

import com.gym.config.ExternalCalls;
import com.gym.plan.domain.AiUnavailableException;
import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Gọi Gemini Interactions API và nhận JSON theo schema. Mọi lỗi thành {@link AiUnavailableException}.
 *
 * <p>Dữ liệu gửi đi chỉ gồm các trường ở 05 mục 7.3. Không ghi log yêu cầu, phản hồi hay câu báo lỗi của Google, vì có
 * thể lặp lại dữ liệu đã gửi. Schema không dùng {@code maxItems}: từng làm Gemini trả 400.
 */
@Component
class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    /** Phiên bản mẫu phản hồi mà {@link #outputOf} đọc được. */
    private static final String API_REVISION = "2026-05-20";
    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    private final RestClient client;
    private final String apiKey;
    private final String model;
    private final Supplier<Duration> retryDelay;

    @Autowired
    GeminiClient(
            @Value("${gym.gemini.url}") String url,
            @Value("${gym.gemini.api-key}") String apiKey,
            @Value("${gym.gemini.model}") String model) {
        this(url, apiKey, model, TIMEOUT, () -> Duration.ofMillis(ThreadLocalRandom.current().nextLong(1000, 2001)));
    }

    /** @param timeout hạn của một lần gọi, tính cả lúc kết nối và đọc hết nội dung */
    GeminiClient(String url, String apiKey, String model, Duration timeout, Supplier<Duration> retryDelay) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(timeout).build();
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(timeout);
        this.client = RestClient.builder().baseUrl(url).requestFactory(requests).build();
        this.apiKey = apiKey;
        this.model = model;
        this.retryDelay = retryDelay;
    }

    String model() {
        return model;
    }

    /** Google bận (429, 503) thì thử lại một lần, nên lâu nhất khoảng hai lần hạn chờ cộng 2 giây. */
    JsonNode generate(String systemInstruction, String input, Map<String, Object> schema) {
        ExternalCalls.requireNoTransaction("Gemini");
        requireConfigured();
        Map<String, Object> body = Map.of(
                "model", model,
                "system_instruction", systemInstruction,
                "input", input,
                "store", false,
                "response_format", Map.of("type", "text", "mime_type", "application/json", "schema", schema));
        Reply reply = call(body);
        if (reply.isBusy()) {
            log.warn("Gemini đang bận (HTTP {}), thử lại một lần", reply.status());
            pause(retryDelay.get());
            reply = call(body);
        }
        if (reply.status() != 200) {
            throw unavailable("HTTP " + reply.status() + errorCodeOf(reply.body()));
        }
        return outputOf(reply.body());
    }

    private Reply call(Map<String, Object> body) {
        try {
            return client.post()
                    .uri("/v1beta/interactions")
                    .header("x-goog-api-key", apiKey)
                    .header("Api-Revision", API_REVISION)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((request, response) -> read(response));
        } catch (RuntimeException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            throw unavailable(cause.getClass().getSimpleName());
        }
    }

    private static Reply read(ClientHttpResponse response) throws IOException {
        return new Reply(response.getStatusCode().value(), response.getBody().readAllBytes());
    }

    private static JsonNode outputOf(byte[] body) {
        try {
            StringBuilder text = new StringBuilder();
            for (JsonNode step : JsonMapper.shared().readTree(body).path("steps")) {
                if (step.path("type").asString("").equals("model_output")) {
                    for (JsonNode part : step.path("content")) {
                        if (part.path("type").asString("").equals("text")) {
                            text.append(part.path("text").asString(""));
                        }
                    }
                }
            }
            JsonNode output = JsonMapper.shared().readTree(text.toString());
            if (output.isObject()) {
                return output;
            }
        } catch (JacksonException e) {
            // Báo chung bên dưới: thông điệp của Jackson có thể chứa nội dung phản hồi.
        }
        throw unavailable("phản hồi không phải JSON theo mẫu");
    }

    /** Chỉ lấy mã lỗi ngắn như {@code invalid_request}, không lấy câu báo lỗi. */
    private static String errorCodeOf(byte[] body) {
        try {
            JsonNode error = JsonMapper.shared().readTree(body).path("error");
            for (String field : new String[] {"status", "code"}) {
                String code = error.path(field).asString("");
                if (code.matches("[A-Za-z_]{1,40}")) {
                    return " " + code;
                }
            }
        } catch (JacksonException e) {
            // Không có mã lỗi.
        }
        return "";
    }

    private void requireConfigured() {
        if (apiKey.isBlank() || model.isBlank()) {
            throw unavailable("thiếu " + (apiKey.isBlank() ? "GEMINI_API_KEY " : "") + (model.isBlank() ? "GEMINI_MODEL" : ""));
        }
    }

    private static AiUnavailableException unavailable(String reason) {
        log.warn("Không gọi được Gemini: {}", reason.strip());
        return new AiUnavailableException("Không gọi được Gemini: " + reason.strip());
    }

    private static void pause(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable("bị dừng khi đang chờ thử lại");
        }
    }

    private record Reply(int status, byte[] body) {

        boolean isBusy() {
            return status == 429 || status == 503;
        }
    }
}

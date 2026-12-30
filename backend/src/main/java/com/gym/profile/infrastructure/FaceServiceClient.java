package com.gym.profile.infrastructure;

import com.gym.config.ExternalCalls;
import com.gym.profile.domain.FaceAnalysis;
import com.gym.profile.domain.FaceAnalyzer;
import com.gym.profile.domain.FaceServiceUnavailableException;
import com.gym.profile.domain.FaceTemplate;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Hợp đồng ở 01 mục 7. */
@Component
class FaceServiceClient implements FaceAnalyzer {

    private static final int DIMENSIONS = 512;

    /** Ngắn hơn hạn 3 giây của healthcheck trong docker-compose.yml, kể cả khi cộng hạn kết nối và hạn đọc. */
    private static final Duration SHORT = Duration.ofSeconds(1);

    /** NFR-01 cho cả lượt check-in 2 giây; quá 5 giây thì người đứng chờ đã nên gặp lễ tân. */
    private static final Duration ANALYZE = Duration.ofSeconds(5);

    private static final Duration ENROLL = Duration.ofSeconds(15);

    private final RestClient health;
    private final RestClient analyze;
    private final RestClient enroll;

    FaceServiceClient(@Value("${gym.face-service.url}") String url) {
        // HTTP/1.1: uvicorn không hỗ trợ nâng cấp lên HTTP/2.
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(SHORT)
                .build();
        this.health = client(http, url, SHORT);
        this.analyze = client(http, url, ANALYZE);
        this.enroll = client(http, url, ENROLL);
    }

    private static RestClient client(HttpClient http, String url, Duration timeout) {
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(timeout);
        return RestClient.builder().baseUrl(url).requestFactory(requests).build();
    }

    @Override
    public FaceAnalysis analyze(byte[] image) {
        JsonNode reply = post(analyze, "/embed", Map.of("image", base64(image)));
        return read(() -> analysisOf(reply, reply.required("modelName").stringValue()));
    }

    @Override
    public Enrollment analyzeEnrollment(List<byte[]> images) {
        JsonNode reply = post(
                enroll, "/enroll-check", Map.of("images", images.stream().map(FaceServiceClient::base64).toList()));
        return read(() -> {
            String modelName = reply.required("modelName").stringValue();
            List<FaceAnalysis> analyses = new ArrayList<>();
            reply.required("images").forEach(image -> analyses.add(analysisOf(image, modelName)));
            if (analyses.size() != images.size()) {
                throw new IllegalArgumentException("sai số ảnh");
            }
            return new Enrollment(analyses, number(reply, "minSimilarity"));
        });
    }

    @Override
    public boolean isUp() {
        ExternalCalls.requireNoTransaction("Face Service");
        try {
            Map<?, ?> body = health.get().uri("/health").retrieve().body(Map.class);
            return body != null && "UP".equals(body.get("status"));
        } catch (RestClientException e) {
            return false;
        }
    }

    /** Tự ghi JSON thành byte: để thư viện ghi thì ở mức DEBUG nó đưa một phần nội dung vào log. */
    private static JsonNode post(RestClient client, String path, Map<String, ?> body) {
        ExternalCalls.requireNoTransaction("Face Service");
        byte[] reply;
        try {
            reply = client.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(JsonMapper.shared().writeValueAsBytes(body))
                    .retrieve()
                    .body(byte[].class);
        } catch (RestClientResponseException e) {
            throw new FaceServiceUnavailableException("HTTP " + e.getStatusCode().value());
        } catch (RestClientException e) {
            throw new FaceServiceUnavailableException(
                    (e.getCause() == null ? e : e.getCause()).getClass().getSimpleName());
        }
        return read(() -> JsonMapper.shared().readTree(reply == null ? new byte[0] : reply));
    }

    /** Lỗi khi đọc phản hồi có thể kèm vector nên không giữ lại nguyên nhân. */
    private static <T> T read(Supplier<T> reader) {
        try {
            return reader.get();
        } catch (JacksonException | IllegalArgumentException e) {
            throw new FaceServiceUnavailableException("phản hồi sai cấu trúc");
        }
    }

    private static FaceAnalysis analysisOf(JsonNode image, String modelName) {
        FaceAnalysis.Status status = FaceAnalysis.Status.valueOf(image.required("status").stringValue());
        FaceTemplate template = status == FaceAnalysis.Status.OK
                ? new FaceTemplate(vector(image.required("embedding")), modelName, number(image, "quality"))
                : null;
        return new FaceAnalysis(
                status,
                image.required("faceCount").intValue(),
                template,
                image.path("lowQuality").booleanValue(false),
                number(image, "spoofScore"));
    }

    private static float[] vector(JsonNode embedding) {
        if (embedding.size() != DIMENSIONS) {
            throw new IllegalArgumentException("sai số chiều");
        }
        float[] vector = new float[DIMENSIONS];
        for (int i = 0; i < DIMENSIONS; i++) {
            vector[i] = (float) embedding.get(i).doubleValue();
        }
        return vector;
    }

    private static Double number(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isNumber() ? value.doubleValue() : null;
    }

    private static String base64(byte[] image) {
        return Base64.getEncoder().encodeToString(image);
    }
}

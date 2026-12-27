package com.gym.profile.infrastructure;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.health.contributor.Status;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Phần {@code faceService} trong {@code /actuator/health} (01 mục 12).
 *
 * <p>Khi hỏng trả {@link #UNAVAILABLE} chứ không phải {@code DOWN}: Spring bỏ qua trạng thái lạ khi tính trạng thái
 * chung, nên Face Service hỏng không làm Docker coi cả backend là hỏng.
 */
@Component("faceServiceHealthIndicator")
class FaceServiceHealthIndicator implements HealthIndicator {

    static final Status UNAVAILABLE = new Status("UNAVAILABLE");

    /** Ngắn hơn hạn 3 giây của healthcheck trong docker-compose.yml, kể cả khi cộng cả hai. */
    private static final Duration TIMEOUT = Duration.ofSeconds(1);

    private final RestClient client;

    FaceServiceHealthIndicator(@Value("${gym.face-service.url}") String url) {
        // HTTP/1.1: uvicorn không hỗ trợ nâng cấp lên HTTP/2.
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(TIMEOUT)
                .build();
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(TIMEOUT);
        this.client = RestClient.builder().baseUrl(url).requestFactory(requests).build();
    }

    @Override
    public Health health() {
        try {
            Map<?, ?> body = client.get().uri("/health").retrieve().body(Map.class);
            boolean up = body != null && "UP".equals(body.get("status"));
            return Health.status(up ? Status.UP : UNAVAILABLE).build();
        } catch (RuntimeException error) {
            return Health.status(UNAVAILABLE).build();
        }
    }
}

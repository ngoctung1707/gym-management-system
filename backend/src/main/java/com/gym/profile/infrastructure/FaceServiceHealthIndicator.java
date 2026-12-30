package com.gym.profile.infrastructure;

import com.gym.profile.domain.FaceAnalyzer;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.health.contributor.Status;
import org.springframework.stereotype.Component;

/**
 * Phần {@code faceService} trong {@code /actuator/health} (01 mục 12).
 *
 * <p>Khi hỏng trả {@link #UNAVAILABLE} chứ không phải {@code DOWN}: Spring bỏ qua trạng thái lạ khi tính trạng thái
 * chung, nên Face Service hỏng không làm Docker coi cả backend là hỏng.
 */
@Component("faceServiceHealthIndicator")
class FaceServiceHealthIndicator implements HealthIndicator {

    static final Status UNAVAILABLE = new Status("UNAVAILABLE");

    private final FaceAnalyzer faceService;

    FaceServiceHealthIndicator(FaceAnalyzer faceService) {
        this.faceService = faceService;
    }

    @Override
    public Health health() {
        return Health.status(faceService.isUp() ? Status.UP : UNAVAILABLE).build();
    }
}

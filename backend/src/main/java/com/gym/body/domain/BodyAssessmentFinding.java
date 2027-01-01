package com.gym.body.domain;

import com.gym.body.FindingBasis;
import com.gym.body.FindingType;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.time.Instant;

/** Một chỉ số vượt ngưỡng, giữ cả số đo và ngưỡng tại lúc đánh giá. */
@Embeddable
public record BodyAssessmentFinding(
        @Enumerated(EnumType.STRING) FindingType type,
        BigDecimal measuredValue,
        BigDecimal thresholdValue,
        @Enumerated(EnumType.STRING) FindingBasis basis,
        Instant measuredAt) {

    /** Không in số liệu sức khỏe. */
    @Override
    public String toString() {
        return "BodyAssessmentFinding[type=" + type + "]";
    }
}

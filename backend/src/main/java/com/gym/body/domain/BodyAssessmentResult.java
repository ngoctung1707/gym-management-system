package com.gym.body.domain;

import com.gym.exercise.ImpactLevel;
import java.math.BigDecimal;
import java.util.List;

/**
 * @param bmi của lần đo mới nhất, đã làm tròn để hiển thị
 * @param suggestMeasure có số đã quá hạn hoặc số ước lượng: nên đo lại
 */
public record BodyAssessmentResult(
        BigDecimal bmi, ImpactLevel maxImpactLevel, List<BodyAssessmentFinding> findings, boolean suggestMeasure) {

    /** Không in số liệu sức khỏe. */
    @Override
    public String toString() {
        return "BodyAssessmentResult[]";
    }
}

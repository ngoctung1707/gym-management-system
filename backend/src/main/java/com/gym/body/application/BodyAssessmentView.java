package com.gym.body.application;

import com.gym.body.GoalCatalog.Goal;
import com.gym.body.domain.BodyAssessmentFinding;
import com.gym.exercise.ImpactLevel;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Đánh giá để hiển thị.
 *
 * @param suggestMeasure tính theo ngày xem; các phần còn lại giữ như lúc đánh giá
 */
public record BodyAssessmentView(
        long id,
        Instant assessedAt,
        BigDecimal bmi,
        ImpactLevel maxImpactLevel,
        List<BodyAssessmentFinding> findings,
        List<Goal> suggestedGoals,
        boolean suggestMeasure) {

    /** Không in số liệu sức khỏe. */
    @Override
    public String toString() {
        return "BodyAssessmentView[id=" + id + "]";
    }
}

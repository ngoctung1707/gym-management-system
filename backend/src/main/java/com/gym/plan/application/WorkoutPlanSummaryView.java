package com.gym.plan.application;

import com.gym.plan.domain.PlanSource;
import com.gym.plan.domain.PlanStatus;
import java.time.Instant;
import java.time.LocalDate;

/** Schema {@code WorkoutPlanSummary}. */
public record WorkoutPlanSummaryView(
        long id,
        GoalRef goal,
        String splitName,
        PlanStatus status,
        PlanSource generatedBy,
        int sessionsPerWeek,
        int maxSessionMinutes,
        LocalDate startDate,
        LocalDate endDate,
        Integer currentWeek,
        int totalWeeks,
        LocalDate nextSessionDate,
        Instant reviewedAt,
        String reviewerName,
        String rejectReason,
        Instant createdAt) {
}

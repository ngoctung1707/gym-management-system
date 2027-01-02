package com.gym.plan.application;

import com.gym.exercise.ExerciseSummary;
import java.time.Instant;
import java.util.List;

/** Schema {@code WorkoutPlanDetail}. */
public record WorkoutPlanDetailView(
        WorkoutPlanSummaryView summary,
        Instant basedOnMeasuredAt,
        boolean measurementStale,
        String disclaimer,
        List<Session> sessions) {

    /** Schema {@code PlanSessionDetail}. */
    public record Session(
            long id,
            long templateId,
            int order,
            int dayOfWeek,
            String name,
            int estimatedMinutes,
            List<Exercise> exercises) {
    }

    /** Schema {@code PlanExerciseItem}. */
    public record Exercise(
            ExerciseSummary exercise,
            int order,
            int sets,
            Integer repMin,
            Integer repMax,
            Integer durationSeconds,
            int restSeconds,
            String overrideReason) {
    }
}

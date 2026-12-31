package com.gym.plan.application;

import com.gym.plan.domain.GenerationStatus;
import com.gym.plan.domain.GenerationType;
import com.gym.plan.domain.PlanGeneration;
import java.time.Instant;

/** Schema {@code PlanGeneration}. */
public record PlanGenerationView(
        long id,
        GenerationType type,
        GenerationStatus status,
        Long workoutPlanId,
        Long mealPlanId,
        String errorCode,
        String suggestion,
        Instant createdAt,
        Instant finishedAt) {

    static PlanGenerationView of(PlanGeneration generation) {
        return new PlanGenerationView(
                generation.id(),
                generation.type(),
                generation.status(),
                generation.workoutPlanId(),
                // Kế hoạch ăn làm ở T2-07.
                null,
                generation.errorCode(),
                suggestionFor(generation.errorCode()),
                generation.createdAt(),
                generation.finishedAt());
    }

    private static String suggestionFor(String errorCode) {
        return switch (errorCode) {
            case null -> null;
            case "CANNOT_FIT_DURATION" -> "Hãy tăng thời lượng mỗi buổi trong hồ sơ tập rồi tạo lại";
            case "NOT_ENOUGH_EXERCISES" ->
                    "Hãy xem lại vùng chấn thương và mục tiêu trong hồ sơ tập, hoặc nhờ huấn luyện viên soạn kế hoạch";
            default -> "Hãy thử lại sau ít phút";
        };
    }
}

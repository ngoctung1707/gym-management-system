package com.gym.plan.domain;

/**
 * Một bài trong buổi, theo thứ tự tập. Trường nào AI bỏ trống thì là {@code null}, để {@link PlanValidator} bắt.
 *
 * @param durationSeconds chỉ có ở bài tính giờ, khi đó {@code repMin}, {@code repMax} rỗng
 */
public record SelectedExercise(
        long exerciseId, Integer sets, Integer repMin, Integer repMax, Integer durationSeconds, Integer restSeconds) {

    SelectedExercise withSetsAtMost(int max) {
        return new SelectedExercise(
                exerciseId, Math.min(sets, max), repMin, repMax, durationSeconds, restSeconds);
    }
}

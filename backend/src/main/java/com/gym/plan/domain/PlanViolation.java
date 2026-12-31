package com.gym.plan.domain;

/**
 * Một lỗi trong kết quả chọn bài.
 *
 * @param session thứ tự buổi, từ 1; {@code null} khi lỗi thuộc cả tuần
 * @param exerciseId {@code null} khi lỗi thuộc cả buổi
 * @param muscle chỉ có với {@link Code#FOCUS_NOT_COVERED}
 */
public record PlanViolation(Code code, Integer session, Long exerciseId, String muscle) {

    static PlanViolation ofPlan(Code code) {
        return new PlanViolation(code, null, null, null);
    }

    static PlanViolation ofSession(Code code, int session) {
        return new PlanViolation(code, session, null, null);
    }

    static PlanViolation ofExercise(Code code, int session, long exerciseId) {
        return new PlanViolation(code, session, exerciseId, null);
    }

    static PlanViolation ofMuscle(Code code, String muscle) {
        return new PlanViolation(code, null, null, muscle);
    }

    public enum Code {
        SESSION_COUNT_MISMATCH,
        EXERCISE_NOT_ALLOWED,
        INVALID_TARGET,
        DUPLICATE_EXERCISE,
        EXERCISE_COUNT,
        DURATION_EXCEEDED,
        FOCUS_NOT_COVERED
    }
}

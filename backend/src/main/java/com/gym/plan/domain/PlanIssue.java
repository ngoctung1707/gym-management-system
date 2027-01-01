package com.gym.plan.domain;

/**
 * Một vấn đề trong bản PT soạn hoặc sửa.
 *
 * @param session thứ tự buổi, từ 1; {@code null} khi thuộc cả kế hoạch
 * @param nextSession buổi ở ngày liền sau, chỉ có khi vấn đề nằm giữa hai buổi
 * @param exerciseId {@code null} khi không thuộc riêng bài nào
 */
public record PlanIssue(IssueSeverity severity, Code code, Integer session, Integer nextSession, Long exerciseId) {

    static PlanIssue ofPlan(Code code) {
        return new PlanIssue(IssueSeverity.WARNING, code, null, null, null);
    }

    static PlanIssue ofSession(IssueSeverity severity, Code code, int session) {
        return new PlanIssue(severity, code, session, null, null);
    }

    static PlanIssue between(IssueSeverity severity, Code code, int session, int nextSession) {
        return new PlanIssue(severity, code, session, nextSession, null);
    }

    static PlanIssue ofExercise(IssueSeverity severity, Code code, int session, long exerciseId) {
        return new PlanIssue(severity, code, session, null, exerciseId);
    }

    public enum Code {
        /** BR-25. */
        REST_DAY_LOCKED,
        /** BR-22, xét theo buổi mẫu. */
        RECOVERY_CONFLICT,
        /** BR-11. */
        EXERCISE_UNAVAILABLE,
        /** BR-16. */
        CONTRAINDICATED,
        /** BR-28. */
        IMPACT_TOO_HIGH,
        DURATION_EXCEEDED,
        EXERCISE_COUNT,
        /** Hai buổi mẫu không chung nhóm cơ, nhưng PT đã thêm bài làm trùng nhóm cơ chính. */
        MUSCLE_OVERLAP,
        PROFILE_CHANGED,
        MEASUREMENT_STALE
    }
}

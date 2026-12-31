package com.gym.plan.domain;

import java.util.List;

/**
 * Kết quả của bộ quy tắc.
 *
 * @param sessions rỗng khi thất bại
 * @param failure {@code null} khi thành công
 */
public record RuleSelection(List<List<SelectedExercise>> sessions, Failure failure) {

    static RuleSelection failed(Failure failure) {
        return new RuleSelection(List.of(), failure);
    }

    /** Trùng tên với {@code errorCode} trả cho ứng dụng. */
    public enum Failure {
        NOT_ENOUGH_EXERCISES,
        CANNOT_FIT_DURATION
    }
}

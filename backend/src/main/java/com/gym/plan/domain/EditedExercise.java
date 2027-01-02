package com.gym.plan.domain;

/**
 * Một bài trong bản PT đang sửa.
 *
 * @param overrideReason lý do giữ bài bị cảnh báo (BR-16, 28), {@code null} khi không ghi
 */
public record EditedExercise(SelectedExercise target, String overrideReason) {

    /** Không in lý do: có thể nhắc tới chấn thương. */
    @Override
    public String toString() {
        return "EditedExercise[exerciseId=" + target.exerciseId() + "]";
    }
}

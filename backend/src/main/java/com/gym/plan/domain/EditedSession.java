package com.gym.plan.domain;

import java.util.List;

/**
 * Một buổi trong bản PT đang sửa, bài theo thứ tự tập.
 *
 * @param templateId buổi mẫu trong danh mục kiểu lịch
 * @param dayOfWeek 1 = thứ Hai … 7 = Chủ nhật
 */
public record EditedSession(long templateId, int dayOfWeek, List<EditedExercise> exercises) {

    public EditedSession {
        exercises = List.copyOf(exercises);
    }

    List<SelectedExercise> targets() {
        return exercises.stream().map(EditedExercise::target).toList();
    }
}

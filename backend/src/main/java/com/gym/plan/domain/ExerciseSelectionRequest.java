package com.gym.plan.domain;

import com.gym.exercise.Level;
import java.util.List;
import java.util.Set;

/**
 * Đầu vào khi chọn bài cho một tuần đã xếp lịch, dùng chung cho AI và bộ quy tắc.
 *
 * @param goal mã mục tiêu
 * @param focusMuscles mã nhóm cơ cần cải thiện
 */
public record ExerciseSelectionRequest(
        String goal,
        Level level,
        List<Session> sessions,
        List<String> focusMuscles,
        Set<Long> favoriteExerciseIds,
        int maxSessionMinutes) {

    public ExerciseSelectionRequest {
        sessions = List.copyOf(sessions);
        focusMuscles = List.copyOf(focusMuscles);
        favoriteExerciseIds = Set.copyOf(favoriteExerciseIds);
    }

    /** @param candidates kết quả của {@link CandidateFilter#forSession} */
    public record Session(SplitCatalog.Template template, List<ExerciseFacts> candidates) {

        public Session {
            candidates = List.copyOf(candidates);
        }
    }
}

package com.gym.exercise;

import java.util.List;
import java.util.Set;

/**
 * Bài tập cho module khác đọc.
 *
 * @param available đã công khai và mọi thiết bị còn trong danh mục (BR-11)
 */
public record ExerciseInfo(
        ExerciseSummary summary,
        boolean perSide,
        List<MuscleGroupInfo> secondaryMuscles,
        Set<BodyRegion> contraindications,
        boolean available) {

    public long id() {
        return summary.id();
    }
}

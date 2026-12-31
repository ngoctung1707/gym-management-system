package com.gym.exercise;

import java.util.List;

/** Phần của bài tập đủ để hiện trong danh sách, đúng schema {@code ExerciseSummary}. */
public record ExerciseSummary(
        long id,
        String name,
        String nameVi,
        ExerciseCategory category,
        Mechanic mechanic,
        Level difficulty,
        ImpactLevel impactLevel,
        MeasurementType measurementType,
        List<MuscleGroupInfo> primaryMuscles,
        List<String> equipmentNames,
        String imageUrl,
        boolean hasVideo,
        boolean isFavorite) {
}

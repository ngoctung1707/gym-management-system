package com.gym.exercise.api;

import com.gym.config.FileStorage;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.exercise.MeasurementType;
import com.gym.exercise.Mechanic;
import com.gym.exercise.application.ExerciseView;
import com.gym.exercise.application.ExerciseView.MuscleGroupView;
import com.gym.exercise.domain.ExerciseContent;
import java.util.List;

/** Schema {@code ExerciseSummary}. */
record ExerciseSummaryResponse(
        long id,
        String name,
        String nameVi,
        ExerciseCategory category,
        Mechanic mechanic,
        Level difficulty,
        ImpactLevel impactLevel,
        MeasurementType measurementType,
        List<MuscleGroupView> primaryMuscles,
        List<String> equipmentNames,
        String imageUrl,
        boolean hasVideo,
        boolean isFavorite) {

    static ExerciseSummaryResponse of(ExerciseView exercise) {
        ExerciseContent content = exercise.content();
        return new ExerciseSummaryResponse(
                exercise.id(),
                content.name(),
                content.nameVi(),
                content.category(),
                content.mechanic(),
                content.difficulty(),
                content.impactLevel(),
                content.measurementType(),
                exercise.primaryMuscles(),
                exercise.equipmentNames(),
                FileStorage.urlOf(content.imagePath()),
                content.videoSource() != null,
                // Bài yêu thích làm ở T3-04.
                false);
    }
}

package com.gym.exercise.api;

import com.gym.config.FileStorage;
import com.gym.exercise.BodyRegion;
import com.gym.exercise.application.ExerciseView;
import com.gym.exercise.application.ExerciseView.MuscleGroupView;
import com.gym.exercise.domain.ExerciseContent;
import com.gym.exercise.domain.VideoSource;
import java.util.List;

/** Schema {@code ExerciseDetail}. */
record ExerciseDetailResponse(
        ExerciseSummaryResponse summary,
        String instructions,
        boolean perSide,
        List<MuscleGroupView> secondaryMuscles,
        List<BodyRegion> contraindications,
        VideoSource videoSource,
        String videoUrl) {

    static ExerciseDetailResponse of(ExerciseView exercise) {
        ExerciseContent content = exercise.content();
        return new ExerciseDetailResponse(
                ExerciseSummaryResponse.of(exercise),
                content.instructions(),
                content.perSide(),
                exercise.secondaryMuscles(),
                content.contraindications().stream().sorted().toList(),
                content.videoSource(),
                content.videoSource() == VideoSource.UPLOAD
                        ? FileStorage.urlOf(content.videoUrl())
                        : content.videoUrl());
    }
}

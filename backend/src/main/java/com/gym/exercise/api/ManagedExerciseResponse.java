package com.gym.exercise.api;

import com.gym.exercise.application.ManagedExerciseView;
import com.gym.exercise.domain.ExerciseSearch.Namesake;
import com.gym.exercise.domain.ExerciseStatus;
import java.time.Instant;
import java.util.List;

/** Schema {@code ManagedExercise}. */
record ManagedExerciseResponse(
        ExerciseDetailResponse detail,
        ExerciseStatus status,
        String createdByName,
        Instant submittedAt,
        String reviewedByName,
        Instant reviewedAt,
        String reviewNote,
        List<Namesake> duplicateOf,
        boolean canEdit) {

    static ManagedExerciseResponse of(ManagedExerciseView view) {
        return new ManagedExerciseResponse(
                ExerciseDetailResponse.of(view.exercise()),
                view.status(),
                view.createdByName(),
                view.submittedAt(),
                view.reviewedByName(),
                view.reviewedAt(),
                view.reviewNote(),
                view.duplicateOf(),
                view.canEdit());
    }
}

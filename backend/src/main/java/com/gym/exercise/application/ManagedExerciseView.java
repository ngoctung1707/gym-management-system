package com.gym.exercise.application;

import com.gym.exercise.domain.ExerciseSearch.Namesake;
import com.gym.exercise.domain.ExerciseStatus;
import java.time.Instant;
import java.util.List;

/** Bài nhìn từ phía người đăng và Admin. */
public record ManagedExerciseView(
        ExerciseView exercise,
        ExerciseStatus status,
        String createdByName,
        Instant submittedAt,
        String reviewedByName,
        Instant reviewedAt,
        String reviewNote,
        List<Namesake> duplicateOf,
        boolean canEdit) {
}

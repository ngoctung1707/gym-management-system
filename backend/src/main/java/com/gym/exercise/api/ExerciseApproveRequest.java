package com.gym.exercise.api;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

record ExerciseApproveRequest(@NotNull(message = "Bắt buộc") Instant submittedAt) {
}

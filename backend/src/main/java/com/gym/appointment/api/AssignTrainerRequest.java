package com.gym.appointment.api;

import jakarta.validation.constraints.NotNull;

record AssignTrainerRequest(
        @NotNull(message = "Bắt buộc") Long memberId, @NotNull(message = "Bắt buộc") Long trainerId) {
}

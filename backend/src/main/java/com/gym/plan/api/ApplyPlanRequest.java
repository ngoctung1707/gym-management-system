package com.gym.plan.api;

import jakarta.validation.constraints.NotNull;

record ApplyPlanRequest(@NotNull(message = "Bắt buộc") Boolean disclaimerAccepted) {
}

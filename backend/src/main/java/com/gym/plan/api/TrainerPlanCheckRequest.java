package com.gym.plan.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

record TrainerPlanCheckRequest(
        @NotNull(message = "Bắt buộc") Long memberId,
        @NotNull(message = "Bắt buộc") Long splitId,
        @NotEmpty(message = "Cần ít nhất một buổi")
        @Size(max = 7, message = "Tối đa 7 buổi")
        List<@NotNull(message = "Bắt buộc") @Valid TrainerPlanSessionRequest> sessions) {
}

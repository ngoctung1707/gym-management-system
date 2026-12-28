package com.gym.membership.api;

import com.gym.membership.domain.PackageStatus;
import jakarta.validation.constraints.NotNull;

record PackageStatusRequest(@NotNull(message = "Bắt buộc") PackageStatus status) {
}

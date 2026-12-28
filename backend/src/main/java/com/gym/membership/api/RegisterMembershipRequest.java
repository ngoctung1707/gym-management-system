package com.gym.membership.api;

import jakarta.validation.constraints.NotNull;

/** @param preferredTrainerId {@code null} nếu không có nguyện vọng */
record RegisterMembershipRequest(@NotNull(message = "Bắt buộc") Long packageId, Long preferredTrainerId) {
}

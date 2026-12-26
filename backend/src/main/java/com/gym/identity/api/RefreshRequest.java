package com.gym.identity.api;

import jakarta.validation.constraints.NotBlank;

record RefreshRequest(@NotBlank(message = "Bắt buộc") String refreshToken) {

    @Override
    public String toString() {
        return "RefreshRequest[]";
    }
}

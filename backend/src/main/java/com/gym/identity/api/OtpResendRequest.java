package com.gym.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record OtpResendRequest(
        @NotBlank(message = "Bắt buộc")
        @Size(max = 160, message = "Tối đa 160 ký tự")
        @Pattern(regexp = Text.NO_CONTROL, message = "Có ký tự không hợp lệ")
        String email) {

    @Override
    public String toString() {
        return "OtpResendRequest[]";
    }
}

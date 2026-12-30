package com.gym.checkin.api;

import com.gym.identity.AccountText;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record KioskDeviceRequest(
        @NotBlank(message = "Bắt buộc")
        @Size(max = 80, message = "Tối đa 80 ký tự")
        @Pattern(regexp = AccountText.NO_CONTROL, message = "Có ký tự không hợp lệ")
        String name) {

    KioskDeviceRequest {
        name = name == null ? null : name.strip();
    }
}

package com.gym.identity.api;

import com.gym.identity.AccountText;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record OtpVerifyRequest(
        @NotBlank(message = "Bắt buộc")
        @Size(max = 160, message = "Tối đa 160 ký tự")
        @Pattern(regexp = AccountText.NO_CONTROL, message = "Có ký tự không hợp lệ")
        String email,

        @NotNull(message = "Bắt buộc")
        @Pattern(regexp = "[0-9]{6}", message = "Mã gồm 6 chữ số")
        String code,

        @Size(max = 120, message = "Tối đa 120 ký tự")
        @Pattern(regexp = AccountText.NO_CONTROL, message = "Có ký tự không hợp lệ")
        String deviceName) {

    @Override
    public String toString() {
        return "OtpVerifyRequest[]";
    }
}

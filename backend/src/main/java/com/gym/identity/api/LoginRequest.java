package com.gym.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Không kiểm tra độ dài mật khẩu ở đây: mật khẩu quá dài là sai thông tin đăng nhập, không phải sai định dạng. */
record LoginRequest(
        @NotBlank(message = "Bắt buộc")
        @Size(max = 160, message = "Tối đa 160 ký tự")
        @Pattern(regexp = NO_CONTROL, message = "Có ký tự không hợp lệ")
        String identifier,

        @NotEmpty(message = "Bắt buộc")
        String password,

        @Size(max = 120, message = "Tối đa 120 ký tự")
        @Pattern(regexp = NO_CONTROL, message = "Có ký tự không hợp lệ")
        String deviceName) {

    /** PostgreSQL không nhận ký tự NUL. */
    private static final String NO_CONTROL = "\\P{Cntrl}*";

    @Override
    public String toString() {
        return "LoginRequest[]";
    }
}

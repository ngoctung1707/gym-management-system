package com.gym.checkin.api;

import com.gym.identity.AccountText;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Phần nào {@code null} thì giữ nguyên. */
record KioskDeviceUpdate(
        @Size(min = 1, max = 80, message = "Từ 1 đến 80 ký tự")
        @Pattern(regexp = AccountText.NO_CONTROL, message = "Có ký tự không hợp lệ")
        String name,

        Boolean isActive) {

    KioskDeviceUpdate {
        name = name == null ? null : name.strip();
    }
}

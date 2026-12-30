package com.gym.exercise.api;

import com.gym.identity.AccountText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Schema {@code ReasonRequest}. Người đăng bài đọc được lý do. */
record RejectRequest(
        @NotNull(message = "Bắt buộc")
        @Size(min = 3, max = 255, message = "Từ 3 đến 255 ký tự")
        @Pattern(regexp = AccountText.NO_CONTROL, message = "Có ký tự không hợp lệ")
        String reason) {

    RejectRequest {
        reason = reason == null ? null : reason.strip();
    }
}

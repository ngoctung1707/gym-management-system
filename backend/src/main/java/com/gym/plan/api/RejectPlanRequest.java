package com.gym.plan.api;

import com.gym.identity.AccountText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.text.Normalizer;

/** Schema {@code ReasonRequest}. Hội viên đọc được lý do. */
record RejectPlanRequest(
        @NotNull(message = "Bắt buộc")
        @Size(min = 3, max = 255, message = "Từ 3 đến 255 ký tự")
        @Pattern(regexp = AccountText.NO_CONTROL, message = "Có ký tự không hợp lệ")
        String reason) {

    RejectPlanRequest {
        reason = reason == null ? null : Normalizer.normalize(reason, Normalizer.Form.NFC).strip();
    }

    /** Không in lý do: có thể nhắc tới chấn thương. */
    @Override
    public String toString() {
        return "RejectPlanRequest[]";
    }
}

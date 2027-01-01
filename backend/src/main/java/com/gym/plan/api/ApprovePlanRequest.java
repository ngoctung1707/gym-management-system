package com.gym.plan.api;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.text.Normalizer;

record ApprovePlanRequest(
        @Size(max = 500, message = "Tối đa 500 ký tự")
        @Pattern(regexp = "[\\P{Cntrl}\\n]*", message = "Có ký tự không hợp lệ")
        String comment) {

    ApprovePlanRequest {
        comment = comment == null || comment.isBlank()
                ? null : Normalizer.normalize(comment, Normalizer.Form.NFC).strip().replace("\r\n", "\n");
    }

    /** Không in nhận xét: có thể nhắc tới chấn thương. */
    @Override
    public String toString() {
        return "ApprovePlanRequest[]";
    }
}

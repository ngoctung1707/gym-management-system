package com.gym.payment.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * @param preferredTrainerId {@code null} nếu hội viên không có nguyện vọng
 * @param note để trống thì thành {@code null}
 */
record CounterPaymentRequest(
        @NotNull(message = "Bắt buộc") Long memberId,

        @NotNull(message = "Bắt buộc") Long packageId,

        @NotNull(message = "Bắt buộc")
        @Pattern(regexp = "CASH|BANK_TRANSFER", message = "Chỉ nhận tiền mặt hoặc chuyển khoản")
        String method,

        Long preferredTrainerId,

        @Size(max = 500, message = "Tối đa 500 ký tự")
        @Pattern(regexp = "[\\P{Cntrl}\\n]*", message = "Có ký tự không hợp lệ")
        String note) {

    CounterPaymentRequest {
        note = note == null || note.isBlank() ? null : note.strip().replace("\r\n", "\n").replace('\t', ' ');
    }
}

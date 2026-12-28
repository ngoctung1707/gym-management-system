package com.gym.payment.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Pattern;

/** @param promotionCode chưa nhận: mã khuyến mãi có ở đợt 3 */
record CreatePaymentRequest(
        @NotNull(message = "Bắt buộc") Long membershipId,

        @NotNull(message = "Bắt buộc")
        @Pattern(regexp = "VNPAY", message = "Chỉ nhận VNPAY")
        String method,

        @Null(message = "Chưa dùng được mã khuyến mãi") String promotionCode) {
}

package com.gym.payment;

/** Đã nhận tiền nhưng không dùng được cho gói nào: Admin phải hoàn lại. Phát trong transaction của thao tác gốc. */
public record RefundRequired(long memberId, long paymentId, long membershipId, long amount) {
}

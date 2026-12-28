package com.gym.payment;

/** Đã nhận tiền và gói đã được kích hoạt. Phát trong transaction của thao tác gốc. */
public record PaymentSucceeded(long memberId, long paymentId, long membershipId, long amount) {
}

package com.gym.payment.application;

import java.time.Instant;

/** @param expiresAt hạn của link, theo giờ thật */
public record Checkout(long paymentId, String transactionRef, String paymentUrl, long amount, Instant expiresAt) {
}

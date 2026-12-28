package com.gym.identity.application;

import java.time.Instant;

/** Hạn của mã vừa gửi. Không có mã. */
public record OtpTicket(String email, Instant expiresAt, Instant resendAfter) {
}

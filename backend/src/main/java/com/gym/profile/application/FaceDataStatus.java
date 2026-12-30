package com.gym.profile.application;

import java.time.Instant;

/** @param enrolledAt {@code null} khi chưa đăng ký */
public record FaceDataStatus(boolean enrolled, Instant enrolledAt, int sampleCount) {
}

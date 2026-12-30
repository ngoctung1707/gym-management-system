package com.gym.identity;

/** Phần hồ sơ huấn luyện viên trả kèm tài khoản. */
public record TrainerSummary(long trainerId, String specialties, String bio) {
}

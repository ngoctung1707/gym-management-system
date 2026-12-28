package com.gym.identity;

import java.time.LocalDate;

/**
 * Phần hồ sơ hội viên trả kèm tài khoản.
 *
 * @param hasTrainer đang có huấn luyện viên phụ trách, không phải chỉ mua gói kèm PT
 */
public record MemberSummary(
        long memberId, String memberCode, Gender gender, LocalDate dateOfBirth, boolean hasTrainer) {
}

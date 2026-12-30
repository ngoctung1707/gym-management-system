package com.gym.membership;

import java.time.LocalDate;

/**
 * Gói kèm PT đang hiệu lực.
 *
 * @param preferredTrainerId nguyện vọng lúc đăng ký, {@code null} nếu không chọn
 */
public record TrainerMembership(
        long membershipId, long memberId, String packageName, LocalDate startDate, Long preferredTrainerId) {
}

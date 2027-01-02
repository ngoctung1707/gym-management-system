package com.gym.plan.application;

import com.gym.profile.MemberContact;
import java.time.Instant;
import java.util.List;

/**
 * Schema {@code PlanReviewItem}.
 *
 * @param warnings cùng bộ kiểm tra và cùng câu với màn duyệt
 */
public record PlanReviewItemView(
        long planId,
        MemberContact member,
        String goalName,
        String splitName,
        int sessionsPerWeek,
        Instant submittedAt,
        List<String> warnings) {

    /** Không in cảnh báo: có thể nhắc tới chấn thương. */
    @Override
    public String toString() {
        return "PlanReviewItemView[planId=" + planId + "]";
    }
}

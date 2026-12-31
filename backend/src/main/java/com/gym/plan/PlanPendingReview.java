package com.gym.plan;

/** Hội viên vừa gửi kế hoạch cho PT duyệt. {@code notification} báo cho PT ở T2-03. */
public record PlanPendingReview(long planId, long memberId, long trainerId) {
}

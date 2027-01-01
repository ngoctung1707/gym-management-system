package com.gym.plan;

/**
 * PT đã duyệt hoặc trả lại kế hoạch. {@code notification} báo cho hội viên ở T2-03.
 *
 * @param message nhận xét khi duyệt, có thể {@code null}; lý do khi trả lại
 */
public record PlanReviewed(long planId, long memberId, long trainerId, boolean approved, String message) {

    /** Không in lời nhắn: có thể nhắc tới chấn thương. */
    @Override
    public String toString() {
        return "PlanReviewed[planId=" + planId + ", approved=" + approved + "]";
    }
}

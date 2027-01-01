package com.gym.appointment;

/**
 * Huấn luyện viên thôi phụ trách hội viên: đổi người, hết gói, hoặc phân công quá ngày cuối. Phát trong transaction của
 * thao tác gốc, đã khóa {@code member}.
 *
 * @param trainerId người vừa thôi phụ trách
 */
public record TrainerAssignmentEnded(long memberId, long trainerId) {
}

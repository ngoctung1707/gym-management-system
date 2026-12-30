package com.gym.exercise;

/**
 * Admin đã duyệt hoặc từ chối một bài. Phát trong transaction của thao tác gốc.
 *
 * @param rejectReason {@code null} khi được duyệt
 */
public record ExerciseReviewed(long exerciseId, String name, long authorUserId, String rejectReason) {

    public boolean approved() {
        return rejectReason == null;
    }
}

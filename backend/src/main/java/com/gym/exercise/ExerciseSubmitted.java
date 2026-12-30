package com.gym.exercise;

/** Huấn luyện viên gửi duyệt một bài. Sửa bài đang chờ duyệt thì không phát lại. Phát trong transaction của thao tác gốc. */
public record ExerciseSubmitted(long exerciseId, String name, long authorUserId) {
}

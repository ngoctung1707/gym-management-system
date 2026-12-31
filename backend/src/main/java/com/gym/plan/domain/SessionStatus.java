package com.gym.plan.domain;

/** Trạng thái của một buổi tập. */
public enum SessionStatus {
    PLANNED,
    ATTENDED,
    /** Buổi lỡ, đã tạo buổi mới thay ở ngày sau. */
    RESCHEDULED,
    /** Buổi lỡ, không lùi được. */
    MISSED,
    /** Buổi bị đẩy ra khỏi tuần, hoặc bỏ vì lý do không do hội viên. */
    SKIPPED
}

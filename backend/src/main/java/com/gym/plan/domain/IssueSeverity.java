package com.gym.plan.domain;

/** Mức của một vấn đề trong bản PT soạn hoặc sửa. */
public enum IssueSeverity {
    /** Không lưu, không duyệt được. */
    BLOCKING,
    /** Lưu được khi đã ghi lý do. */
    NEEDS_REASON,
    WARNING
}

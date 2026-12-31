package com.gym.plan.domain;

/** Trạng thái của một yêu cầu tạo kế hoạch. */
public enum GenerationStatus {
    QUEUED,
    RUNNING,
    SUCCEEDED,
    FAILED
}

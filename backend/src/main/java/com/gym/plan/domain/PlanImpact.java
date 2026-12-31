package com.gym.plan.domain;

/** Đổi hồ sơ tập ảnh hưởng tới kế hoạch đang chạy ra sao (BR-25). */
public enum PlanImpact {
    NONE,
    DAYS_CHANGED_NEXT_WEEK,
    NEW_PLAN_NEEDED
}

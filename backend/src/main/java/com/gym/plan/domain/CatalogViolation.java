package com.gym.plan.domain;

/**
 * Một chỗ danh mục vi phạm BR-26.
 *
 * @param subject mã mục tiêu hoặc mã kiểu lịch
 * @param sessionCount số buổi gây lỗi, chỉ có với {@link Code#MIXED_ADJACENCY}
 */
public record CatalogViolation(Code code, String subject, Integer sessionCount) {

    public enum Code {
        /** Mục tiêu không có kiểu lịch 1 buổi cho mọi trình độ, nên có người không xếp được lịch. */
        GOAL_WITHOUT_FALLBACK_SPLIT,
        /** Hai kiểu lịch của một mục tiêu cùng thứ tự ưu tiên. */
        DUPLICATE_PRIORITY,
        /** Có cặp buổi kế nhau chung nhóm cơ, có cặp thì không: lùi lịch sẽ không an toàn. */
        MIXED_ADJACENCY
    }
}

package com.gym.membership.domain;

public enum MembershipStatus {
    PENDING_PAYMENT,
    /** Đã trả tiền, chờ gói đang dùng hết hạn. */
    UPCOMING,
    ACTIVE,
    /** Bảo lưu, mức Could: chưa có thao tác nào tạo ra trạng thái này. */
    PAUSED,
    EXPIRED,
    CANCELLED
}

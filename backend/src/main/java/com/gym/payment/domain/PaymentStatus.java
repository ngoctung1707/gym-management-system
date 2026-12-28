package com.gym.payment.domain;

public enum PaymentStatus {
    PENDING,
    SUCCESS,
    /** Chưa phải trạng thái cuối: VNPay báo thành công muộn thì vẫn thành {@link #SUCCESS}. */
    FAILED,
    /** Mức Could: chưa có thao tác nào tạo ra trạng thái này. */
    REFUNDED
}

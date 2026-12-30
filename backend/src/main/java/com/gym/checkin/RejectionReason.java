package com.gym.checkin;

import com.gym.config.ErrorCode;

/** Lý do một lượt check-in bị từ chối. Tên trùng với mã lỗi trả cho Kiosk. */
public enum RejectionReason {
    NOT_RECOGNIZED,
    SPOOF_SUSPECTED,
    INVALID_QR,
    NO_MEMBERSHIP,
    MEMBERSHIP_EXPIRED,
    MEMBERSHIP_PAUSED,
    MEMBERSHIP_UPCOMING,
    ACCOUNT_LOCKED;

    public ErrorCode errorCode() {
        return ErrorCode.valueOf(name());
    }
}

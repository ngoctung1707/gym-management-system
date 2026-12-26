package com.gym.config;

/** Gọi phương thức chuyển trạng thái của entity sai thời điểm. Luôn trả 409 (02 mục về máy trạng thái). */
public class IllegalStateTransitionException extends BusinessException {

    public IllegalStateTransitionException(ErrorCode code) {
        super(code);
        if (code.status() != 409) {
            throw new IllegalArgumentException(code + " không phải mã lỗi 409");
        }
    }
}

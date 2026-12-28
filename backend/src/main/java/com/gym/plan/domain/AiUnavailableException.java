package com.gym.plan.domain;

/** Không lấy được kết quả từ AI; nơi gọi chuyển sang bộ quy tắc (BR-46). Thông điệp không chứa dữ liệu đã gửi. */
public class AiUnavailableException extends RuntimeException {

    public AiUnavailableException(String message) {
        super(message);
    }
}

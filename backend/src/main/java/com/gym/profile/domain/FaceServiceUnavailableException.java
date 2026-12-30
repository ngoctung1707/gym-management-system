package com.gym.profile.domain;

/** Không dùng được Face Service. Thông điệp được ghi log nên không chứa nội dung gửi, nhận. */
public class FaceServiceUnavailableException extends RuntimeException {

    public FaceServiceUnavailableException(String message) {
        super(message);
    }
}

package com.gym.identity.domain;

/** Không gửi được email. Thông điệp không chứa địa chỉ người nhận và nội dung thư. */
public class EmailDeliveryException extends RuntimeException {

    public EmailDeliveryException(String message) {
        super(message);
    }
}

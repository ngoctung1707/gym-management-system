package com.gym.identity.domain;

/** Gửi email chữ thường tới một người. Không gọi khi đang mở transaction. */
public interface EmailSender {

    /** @throws EmailDeliveryException khi máy chủ không nhận thư hoặc chưa cấu hình */
    void send(String to, String subject, String text);
}

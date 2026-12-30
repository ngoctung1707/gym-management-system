package com.gym.identity;

/**
 * Một kênh WebSocket và quyền để nghe kênh đó. Module có kênh thì khai báo thành bean; kênh không khai báo thì không ai
 * nghe được.
 *
 * @param destination đúng nguyên văn, không nhận mẫu có dấu sao
 * @param permission mã trong bảng {@code permission}
 */
public record TopicPermission(String destination, String permission) {
}

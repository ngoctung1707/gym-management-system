package com.gym.identity;

import java.util.UUID;

/**
 * Người đang đăng nhập. Controller nhận qua {@code @AuthenticationPrincipal}.
 *
 * @param sessionId chuỗi phiên của thiết bị đang dùng
 */
public record CurrentUser(long userId, UUID sessionId, boolean mustChangePassword) {
}

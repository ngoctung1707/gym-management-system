package com.gym.identity;

/**
 * Tài khoản cho module khác đọc.
 *
 * @param status tên trong {@code UserStatus}
 * @param active đăng nhập được: đã xác thực và không bị khóa
 */
public record AccountInfo(long userId, String fullName, String email, String phone, String status, boolean active) {

    @Override
    public String toString() {
        return "AccountInfo[userId=" + userId + "]";
    }
}

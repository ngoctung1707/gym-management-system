package com.gym.identity;

/** Họ tên và liên hệ do người dùng nhập, đã chuẩn hóa bằng {@link AccountText}. */
public record AccountDetails(String fullName, String email, String phone) {

    @Override
    public String toString() {
        return "AccountDetails[]";
    }
}

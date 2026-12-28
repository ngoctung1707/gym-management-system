package com.gym.identity.application;

import com.gym.identity.Gender;
import java.time.LocalDate;

/** Dữ liệu đăng ký đã kiểm tra và chuẩn hóa ở tầng api. */
public record Registration(
        String fullName, String email, String phone, String password, Gender gender, LocalDate dateOfBirth) {

    @Override
    public String toString() {
        return "Registration[]";
    }
}

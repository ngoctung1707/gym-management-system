package com.gym.identity.api;

import com.gym.identity.Gender;
import com.gym.identity.application.Registration;
import com.gym.identity.domain.LoginIdentifier;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Email, SĐT, họ tên được chuẩn hóa trước khi kiểm tra. */
record RegisterRequest(
        @NotBlank(message = "Bắt buộc")
        @Size(max = 120, message = "Tối đa 120 ký tự")
        @Pattern(regexp = Text.NO_CONTROL, message = "Có ký tự không hợp lệ")
        String fullName,

        @NotNull(message = "Bắt buộc")
        @Size(max = 160, message = "Tối đa 160 ký tự")
        @Pattern(regexp = Text.EMAIL, message = "Email chưa đúng, ví dụ ten@example.com")
        String email,

        @NotNull(message = "Bắt buộc")
        @Pattern(regexp = "0[0-9]{9}", message = "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0")
        String phone,

        @NotNull(message = "Bắt buộc") @NewPassword String password,

        @NotNull(message = "Bắt buộc") Gender gender,

        @NotNull(message = "Bắt buộc") @BirthDate LocalDate dateOfBirth,

        @NotNull(message = "Bắt buộc")
        @AssertTrue(message = "Bạn cần đồng ý với điều khoản để tạo tài khoản")
        Boolean acceptTerms) {

    RegisterRequest {
        fullName = fullName == null ? null : fullName.strip().replaceAll(" +", " ");
        email = email == null ? null : LoginIdentifier.normalizeEmail(email);
        phone = phone == null ? null : LoginIdentifier.normalizePhone(phone);
    }

    Registration toRegistration() {
        return new Registration(fullName, email, phone, password, gender, dateOfBirth);
    }

    @Override
    public String toString() {
        return "RegisterRequest[]";
    }
}

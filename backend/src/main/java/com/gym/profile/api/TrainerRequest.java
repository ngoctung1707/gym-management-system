package com.gym.profile.api;

import com.gym.identity.AccountDetails;
import com.gym.identity.AccountText;
import com.gym.profile.domain.TrainerDetails;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.Range;

/** Chữ được chuẩn hóa trước khi kiểm tra; ô không bắt buộc để trống lưu thành {@code null}. */
record TrainerRequest(
        @NotBlank(message = "Bắt buộc")
        @Size(max = 120, message = "Tối đa 120 ký tự")
        @Pattern(regexp = AccountText.NO_CONTROL, message = "Có ký tự không hợp lệ")
        String fullName,

        @NotNull(message = "Bắt buộc")
        @Size(max = 160, message = "Tối đa 160 ký tự")
        @Pattern(regexp = AccountText.EMAIL, message = "Email chưa đúng, ví dụ ten@example.com")
        String email,

        @NotNull(message = "Bắt buộc")
        @Pattern(regexp = AccountText.PHONE, message = "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0")
        String phone,

        @Size(max = 2_000, message = "Tối đa 2.000 ký tự")
        @Pattern(regexp = LINES, message = "Có ký tự không hợp lệ")
        String bio,

        @Size(max = 255, message = "Tối đa 255 ký tự")
        @Pattern(regexp = AccountText.NO_CONTROL, message = "Có ký tự không hợp lệ")
        String specialties,

        @Size(max = 2_000, message = "Tối đa 2.000 ký tự")
        @Pattern(regexp = LINES, message = "Có ký tự không hợp lệ")
        String certificates,

        @Range(min = 0, max = 60, message = "Từ 0 đến 60 năm")
        Integer experienceYears,

        @NotNull(message = "Bắt buộc")
        @Range(min = 1, max = 200, message = "Từ 1 đến 200 học viên")
        Integer maxMembers,

        @NotNull(message = "Bắt buộc") Boolean isPublic) {

    private static final String LINES = "[\\P{Cntrl}\\n]*";

    TrainerRequest {
        fullName = AccountText.fullName(fullName);
        email = AccountText.email(email);
        phone = AccountText.phone(phone);
        bio = lines(bio);
        specialties = specialties == null || specialties.isBlank() ? null : specialties.strip();
        certificates = lines(certificates);
    }

    private static String lines(String text) {
        return text == null || text.isBlank() ? null : text.strip().replace("\r\n", "\n").replace('\t', ' ');
    }

    AccountDetails account() {
        return new AccountDetails(fullName, email, phone);
    }

    TrainerDetails details() {
        return new TrainerDetails(bio, specialties, certificates, experienceYears, maxMembers, isPublic);
    }

    @Override
    public String toString() {
        return "TrainerRequest[]";
    }
}

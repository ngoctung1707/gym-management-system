package com.gym.membership.api;

import com.gym.membership.domain.PackageTerms;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.Range;

/** Tên, mô tả được chuẩn hóa trước khi kiểm tra; mô tả trống lưu thành {@code null}. */
record PackageRequest(
        @NotBlank(message = "Bắt buộc")
        @Size(max = 120, message = "Tối đa 120 ký tự")
        @Pattern(regexp = "\\P{Cntrl}*", message = "Có ký tự không hợp lệ")
        String name,

        @Size(max = 1000, message = "Tối đa 1.000 ký tự")
        @Pattern(regexp = "[\\P{Cntrl}\\n]*", message = "Có ký tự không hợp lệ")
        String description,

        @NotNull(message = "Bắt buộc")
        @Range(min = 1, max = 3_650, message = "Từ 1 đến 3.650 ngày")
        Integer durationDays,

        @NotNull(message = "Bắt buộc")
        @Range(min = 5_000, max = 999_999_999, message = "Từ 5.000đ đến 999.999.999đ")
        Long price,

        @NotNull(message = "Bắt buộc")
        @Range(min = 0, max = 365, message = "Từ 0 đến 365 buổi")
        Integer ptSessionCount,

        @NotNull(message = "Bắt buộc")
        @Range(min = 0, max = 365, message = "Từ 0 đến 365 ngày")
        Integer maxFreezeDays) {

    PackageRequest {
        name = name == null ? null : name.strip();
        description = description == null || description.isBlank()
                ? null
                : description.strip().replace("\r\n", "\n").replace('\t', ' ');
    }

    PackageTerms toTerms() {
        return new PackageTerms(name, description, durationDays, price, ptSessionCount, maxFreezeDays);
    }
}

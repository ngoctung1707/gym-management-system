package com.gym.identity;

import java.time.LocalDate;

/** Phần hồ sơ hội viên trả kèm tài khoản. */
public record MemberSummary(long memberId, String memberCode, Gender gender, LocalDate dateOfBirth) {
}

package com.gym.profile.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.identity.Gender;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MemberTests {

    /** Sinh 29/02 thì năm không nhuận đủ tuổi từ 01/03. */
    @ParameterizedTest
    @CsvSource({
        "2008-12-28, 2026-12-27, 17, false", "2008-12-28, 2026-12-28, 18, true",
        "2008-02-29, 2026-02-28, 17, false", "2008-02-29, 2026-03-01, 18, true",
        "1990-01-01, 2026-12-28, 36, true", "2027-01-01, 2026-12-28, 0, false"
    })
    void tuoiTinhDenMotNgay(LocalDate dateOfBirth, LocalDate date, int age, boolean eligible) {
        Member member = Member.selfRegistered(1L, "HV0001", Gender.MALE, dateOfBirth, "bi-mat", Instant.EPOCH);

        assertThat(member.ageOn(date)).isEqualTo(age);
        assertThat(member.isAppEligible(date)).isEqualTo(eligible);
    }
}

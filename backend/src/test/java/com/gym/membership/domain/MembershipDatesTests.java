package com.gym.membership.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.membership.MembershipStatus;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Tag("algorithm")
class MembershipDatesTests {

    @Test
    void khopCaKiemThu() {
        JsonNode cases = JsonMapper.shared()
                .readTree(Path.of("src/test/resources/ca-kiem-thu/07-goi-lich-thanh-toan.json").toFile())
                .get("membershipDates");
        assertThat(cases.size()).isEqualTo(4);
        for (JsonNode sample : cases) {
            JsonNode input = sample.get("dauVao");
            JsonNode expected = sample.get("ketQua");
            JsonNode currentEnd = input.get("currentEndDate");

            MembershipDates dates = MembershipDates.of(
                    LocalDate.parse(input.get("today").asString()),
                    currentEnd.isNull() ? null : LocalDate.parse(currentEnd.asString()),
                    input.get("durationDays").asInt());

            assertThat(dates).as(sample.get("ten").asString()).isEqualTo(new MembershipDates(
                    LocalDate.parse(expected.get("startDate").asString()),
                    LocalDate.parse(expected.get("endDate").asString()),
                    MembershipStatus.valueOf(expected.get("status").asString())));
        }
    }

    @Test
    void goiMotNgayBatDauVaKetThucCungNgay() {
        LocalDate today = LocalDate.of(2028, 2, 29);

        assertThat(MembershipDates.of(today, null, 1))
                .isEqualTo(new MembershipDates(today, today, MembershipStatus.ACTIVE));
    }
}

package com.gym.job.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 28/12/2026 là thứ Hai. */
class DailyScheduleTests {

    private static final DailySchedule CLOSE_DAY = JobName.CLOSE_DAY.daily();
    private static final DailySchedule WEEKLY = JobName.WEEKLY_CYCLE.daily();

    @ParameterizedTest
    @CsvSource({
        "2026-12-28T22:59:59, 2026-12-27",
        "2026-12-28T23:00:00, 2026-12-28",
        "2026-12-29T00:00:00, 2026-12-28",
        "2027-01-01T08:00:00, 2026-12-31"
    })
    void dungGioThiDenHan(LocalDateTime now, LocalDate expected) {
        assertThat(CLOSE_DAY.latestDue(now)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-12-28T00:14:59, 2026-12-21",
        "2026-12-28T00:15:00, 2026-12-28",
        "2027-01-03T23:59:00, 2026-12-28"
    })
    void tacVuTuanChiChayThuHai(LocalDateTime now, LocalDate expected) {
        assertThat(WEEKLY.latestDue(now)).isEqualTo(expected);
    }

    @Test
    void chuaChayLanNaoThiKhongBuNguoc() {
        assertThat(CLOSE_DAY.due(null, List.of(), at("2026-12-28T10:00"))).isEqualTo(dates("2026-12-27"));
        assertThat(WEEKLY.due(null, List.of(), at("2026-12-31T10:00"))).isEqualTo(dates("2026-12-28"));
    }

    @Test
    void buDuCacNgayBiLoTheoThuTu() {
        assertThat(CLOSE_DAY.due(date("2026-12-24"), List.of(), at("2026-12-28T10:00")))
                .isEqualTo(dates("2026-12-25", "2026-12-26", "2026-12-27"));
        assertThat(WEEKLY.due(date("2026-12-07"), List.of(), at("2026-12-28T10:00")))
                .isEqualTo(dates("2026-12-14", "2026-12-21", "2026-12-28"));
    }

    @Test
    void daChayRoiThiThoi() {
        assertThat(CLOSE_DAY.due(date("2026-12-27"), List.of(), at("2026-12-28T10:00"))).isEmpty();
    }

    @Test
    void ngayChuaXongDungTruocCacNgaySau() {
        assertThat(CLOSE_DAY.due(date("2026-12-25"), dates("2026-12-25", "2026-12-20"), at("2026-12-28T10:00")))
                .isEqualTo(dates("2026-12-20", "2026-12-25", "2026-12-26", "2026-12-27"));
    }

    private static LocalDateTime at(String text) {
        return LocalDateTime.parse(text);
    }

    private static LocalDate date(String text) {
        return LocalDate.parse(text);
    }

    private static List<LocalDate> dates(String... texts) {
        return Arrays.stream(texts).map(LocalDate::parse).toList();
    }
}

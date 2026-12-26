package com.gym.config.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DemoClockTests {

    private static final Instant REAL_START = Instant.parse("2026-12-27T03:00:00Z");
    private static final Instant SIMULATED = Instant.parse("2027-01-04T16:00:00Z");

    private final ManualClock real = new ManualClock();
    private final DemoClock clock = new DemoClock(real);

    @Test
    void chuaDatThiLaGioThat() {
        assertThat(clock.instant()).isEqualTo(REAL_START);
        assertThat(clock.isOverridden()).isFalse();
    }

    @Test
    void gioGiaLapChayTiep() {
        clock.set(SIMULATED);
        assertThat(clock.instant()).isEqualTo(SIMULATED);
        assertThat(clock.isOverridden()).isTrue();

        real.advance(Duration.ofMinutes(90));

        assertThat(clock.instant()).isEqualTo(SIMULATED.plus(Duration.ofMinutes(90)));
        assertThat(clock.millis()).isEqualTo(clock.instant().toEpochMilli());
    }

    @Test
    void datLaiTinhTuGioThatKhongCongDon() {
        clock.set(SIMULATED);
        Instant earlier = REAL_START.minus(Duration.ofDays(30));

        clock.set(earlier);

        assertThat(clock.instant()).isEqualTo(earlier);
    }

    @Test
    void guiNullVeGioThat() {
        clock.set(SIMULATED);
        real.advance(Duration.ofMinutes(5));

        clock.set(null);

        assertThat(clock.instant()).isEqualTo(REAL_START.plus(Duration.ofMinutes(5)));
        assertThat(clock.isOverridden()).isFalse();
    }

    @Test
    void banDoiMuiGioVanTheoGioGiaLap() {
        Clock utc = clock.withZone(ZoneOffset.UTC);

        clock.set(Instant.parse("2027-01-04T18:00:00Z"));

        assertThat(LocalDate.now(clock)).isEqualTo("2027-01-05");
        assertThat(LocalDate.now(utc)).isEqualTo("2027-01-04");
    }

    /** Giờ thật giả định, chỉ đổi khi kiểm thử yêu cầu. */
    private static final class ManualClock extends Clock {

        private Instant now = REAL_START;

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("Asia/Ho_Chi_Minh");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            ManualClock base = this;
            return new Clock() {
                @Override
                public Instant instant() {
                    return base.instant();
                }

                @Override
                public ZoneId getZone() {
                    return zone;
                }

                @Override
                public Clock withZone(ZoneId other) {
                    return base.withZone(other);
                }
            };
        }
    }
}

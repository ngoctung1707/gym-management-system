package com.gymtest;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.function.Supplier;

/** Mẫu vi phạm quy tắc lấy giờ. Phương thức có tên bắt đầu bằng {@code allowed} là cách dùng đúng. */
class SystemTimeUser {

    LocalDate noArgument() {
        return LocalDate.now();
    }

    LocalDateTime zoneOnly() {
        return LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    Supplier<Instant> methodReference() {
        return Instant::now;
    }

    Date newDate() {
        return new Date();
    }

    Supplier<Date> newDateReference() {
        return Date::new;
    }

    long currentTimeMillis() {
        return System.currentTimeMillis();
    }

    Clock systemClock() {
        return Clock.systemUTC();
    }

    LocalDate allowedClock(Clock clock) {
        return LocalDate.now(clock);
    }

    Date allowedDateFromMillis(Clock clock) {
        return new Date(clock.millis());
    }
}

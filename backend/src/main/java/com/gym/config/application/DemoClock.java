package com.gym.config.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Đồng hồ chỉnh được, chỉ có ở cấu hình {@code demo}. Giữ độ lệch so với giờ thật nên sau khi đặt vẫn chạy tiếp.
 * Độ lệch nằm trong bộ nhớ: khởi động lại thì về giờ thật.
 */
public final class DemoClock extends Clock {

    private final Clock real;
    private final AtomicReference<Duration> offset;

    DemoClock(Clock real) {
        this(real, new AtomicReference<>());
    }

    private DemoClock(Clock real, AtomicReference<Duration> offset) {
        this.real = real;
        this.offset = offset;
    }

    /** {@code null} để về giờ thật. */
    public void set(Instant now) {
        offset.set(now == null ? null : Duration.between(real.instant(), now));
    }

    public boolean isOverridden() {
        return offset.get() != null;
    }

    @Override
    public Instant instant() {
        Duration current = offset.get();
        return current == null ? real.instant() : real.instant().plus(current);
    }

    @Override
    public ZoneId getZone() {
        return real.getZone();
    }

    /** Dùng chung độ lệch với bản gốc. */
    @Override
    public Clock withZone(ZoneId zone) {
        return new DemoClock(real.withZone(zone), offset);
    }
}

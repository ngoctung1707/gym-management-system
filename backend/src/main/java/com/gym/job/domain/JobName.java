package com.gym.job.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Optional;

/** Tên và lịch của các tác vụ định kỳ, đúng bảng ở đầu docs/04-api.yaml. */
public enum JobName {

    EXPIRE_PENDING_PAYMENTS("expirePendingPayments", Duration.ofMinutes(1)),
    RECONCILE_PAYMENTS("reconcilePayments", Duration.ofMinutes(1)),
    APPOINTMENT_TICK("appointmentTick", Duration.ofMinutes(15)),
    MEMBERSHIP_ROLLOVER("membershipRollover", new DailySchedule(LocalTime.of(0, 5), null)),
    WEEKLY_CYCLE("weeklyCycle", new DailySchedule(LocalTime.of(0, 15), DayOfWeek.MONDAY)),
    CLOSE_DAY("closeDay", new DailySchedule(LocalTime.of(23, 0), null));

    private final String code;
    private final Duration interval;
    private final DailySchedule daily;

    JobName(String code, Duration interval) {
        this.code = code;
        this.interval = interval;
        this.daily = null;
    }

    JobName(String code, DailySchedule daily) {
        this.code = code;
        this.interval = null;
        this.daily = daily;
    }

    public static Optional<JobName> ofCode(String code) {
        return Arrays.stream(values()).filter(name -> name.code.equals(code)).findFirst();
    }

    public String code() {
        return code;
    }

    /** Tác vụ theo ngày: mỗi ngày một dòng {@code job_run}, được chạy bù. Còn lại chạy lặp theo {@link #interval}. */
    public boolean isDaily() {
        return daily != null;
    }

    /** {@code null} nếu là tác vụ chạy lặp. */
    public DailySchedule daily() {
        return daily;
    }

    /** {@code null} nếu là tác vụ theo ngày. */
    public Duration interval() {
        return interval;
    }
}

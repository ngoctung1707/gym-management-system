package com.gym.job.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

/** Giờ chạy của tác vụ theo ngày. {@code onlyOn} là {@code null} khi chạy mọi ngày. */
public record DailySchedule(LocalTime at, DayOfWeek onlyOn) {

    public boolean runsOn(LocalDate date) {
        return onlyOn == null || date.getDayOfWeek() == onlyOn;
    }

    /** Ngày gần nhất đã đến giờ chạy, tính cả đúng giờ. */
    public LocalDate latestDue(LocalDateTime now) {
        LocalDate date = now.toLocalTime().isBefore(at) ? now.toLocalDate().minusDays(1) : now.toLocalDate();
        while (!runsOn(date)) {
            date = date.minusDays(1);
        }
        return date;
    }

    /**
     * Các ngày phải chạy, từ sớm tới muộn. Chưa chạy lần nào thì chỉ chạy ngày đến hạn gần nhất, không bù ngược.
     *
     * @param lastRun ngày mới nhất đã có trong {@code job_run}, không tính ngày sau {@link #latestDue}; có thể
     *         {@code null}
     * @param unfinished các ngày phải chạy lại
     */
    public List<LocalDate> due(LocalDate lastRun, Collection<LocalDate> unfinished, LocalDateTime now) {
        LocalDate latest = latestDue(now);
        TreeSet<LocalDate> dates = new TreeSet<>(unfinished);
        LocalDate first = lastRun == null ? latest : lastRun.plusDays(1);
        for (LocalDate date = first; !date.isAfter(latest); date = date.plusDays(1)) {
            if (runsOn(date)) {
                dates.add(date);
            }
        }
        return List.copyOf(dates);
    }
}

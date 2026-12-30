package com.gym.checkin.application;

import com.gym.checkin.domain.CheckInLog;
import com.gym.checkin.domain.CheckInLog.Entry;
import com.gym.checkin.domain.CheckInLog.Period;
import com.gym.checkin.domain.CheckInResult;
import com.gym.config.GymCalendar;
import com.gym.config.PageResponse;
import com.gym.profile.MemberContact;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Nhật ký check-in cho Admin (UC-CHK-05). */
@Service
@Transactional(readOnly = true)
public class CheckInQueryService {

    private static final Duration RECENT = Duration.ofHours(2);

    private final CheckInLog log;
    private final ProfileApi profiles;
    private final GymCalendar calendar;
    private final Clock clock;

    CheckInQueryService(CheckInLog log, ProfileApi profiles, GymCalendar calendar, Clock clock) {
        this.log = log;
        this.profiles = profiles;
        this.calendar = calendar;
        this.clock = clock;
    }

    /**
     * @param date {@code null} là hôm nay
     * @param result {@code null} là cả hai
     */
    public PageResponse<CheckInFeedEntry> list(LocalDate date, CheckInResult result, int page, int size) {
        Period period = dayOf(date == null ? calendar.today() : date);
        List<Entry> entries = log.find(period, result, size, (long) page * size);
        Map<Long, MemberContact> members = profiles.findContacts(
                entries.stream().map(Entry::memberId).filter(Objects::nonNull).distinct().toList());
        return new PageResponse<>(
                entries.stream()
                        .map(entry -> new CheckInFeedEntry(
                                entry.occurredAt(),
                                entry.method(),
                                entry.memberId() == null ? null : members.get(entry.memberId()),
                                entry.reason(),
                                entry.note(),
                                entry.kioskName()))
                        .toList(),
                page, size, log.count(period, result));
    }

    public Summary summary() {
        Period today = dayOf(calendar.today());
        Instant now = clock.instant();
        return new Summary(
                log.count(today, CheckInResult.ACCEPTED),
                log.count(new Period(now.minus(RECENT), now.plusMillis(1)), CheckInResult.ACCEPTED),
                log.count(today, CheckInResult.REJECTED));
    }

    /** Theo giờ Việt Nam. */
    private Period dayOf(LocalDate date) {
        return new Period(
                date.atStartOfDay(clock.getZone()).toInstant(),
                date.plusDays(1).atStartOfDay(clock.getZone()).toInstant());
    }

    public record Summary(long todayCount, long lastTwoHoursCount, long rejectedTodayCount) {
    }
}

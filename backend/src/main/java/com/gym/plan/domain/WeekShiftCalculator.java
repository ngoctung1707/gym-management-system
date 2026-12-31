package com.gym.plan.domain;

import com.gym.plan.domain.ShiftResult.Closing;
import com.gym.plan.domain.ShiftResult.Obstacle;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Lùi lịch trong tuần (05 mục 4; BR-12 → 15, BR-40). Java thuần, chỉ tính, không lưu. */
public final class WeekShiftCalculator {

    private WeekShiftCalculator() {
    }

    /**
     * Buổi bị lỡ nhận ngày của buổi tự tập kế tiếp, các buổi sau dồn theo, buổi cuối bị bỏ. Buổi PT đứng yên.
     *
     * @param week mọi buổi của đúng một tuần, gồm cả buổi PT và buổi đã tập
     * @param missedId buổi {@code SELF}, {@code PLANNED} bị lỡ hoặc rơi vào ngày nghỉ
     * @param closures ngày phòng nghỉ
     * @param reason {@code MISSED_SHIFT} hoặc {@code HOLIDAY}
     * @param nextMondayMuscles nhóm cơ của buổi thứ Hai tuần sau; rỗng khi không có buổi, phòng nghỉ hoặc hết kế hoạch
     */
    public static ShiftResult shift(List<WeekSession> week, String missedId, Set<LocalDate> closures,
            SessionStatusReason reason, Set<String> nextMondayMuscles) {
        WeekSession missed = week.stream().filter(session -> session.id().equals(missedId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không có buổi " + missedId));
        requireValid(week, missed, reason);

        List<WeekSession> chain = week.stream()
                .filter(session -> session.isPlannedSelf() && session.date().isAfter(missed.date())
                        && !closures.contains(session.date()))
                .sorted(Comparator.comparing(WeekSession::date))
                .toList();
        if (chain.isEmpty()) {
            return notShifted(missed, reason, Obstacle.NO_TRAINING_DAY_LEFT);
        }

        List<ShiftResult.Move> moved = new ArrayList<>();
        for (int i = 0; i < chain.size() - 1; i++) {
            moved.add(new ShiftResult.Move(chain.get(i).id(), chain.get(i + 1).date()));
        }
        ShiftResult result = new ShiftResult(null,
                new Closing(missed.id(), SessionStatus.RESCHEDULED, reason),
                new ShiftResult.Replacement(missed.id(), chain.getFirst().date()),
                moved,
                new Closing(chain.getLast().id(), SessionStatus.SKIPPED, reason));

        return violatesRecovery(result.applyTo(week, missed.id() + "'"), nextMondayMuscles)
                ? notShifted(missed, reason, Obstacle.RECOVERY_CONFLICT)
                : result;
    }

    private static ShiftResult notShifted(WeekSession missed, SessionStatusReason reason, Obstacle obstacle) {
        Closing closing = reason == SessionStatusReason.HOLIDAY
                ? new Closing(missed.id(), SessionStatus.SKIPPED, SessionStatusReason.HOLIDAY)
                : new Closing(missed.id(), SessionStatus.MISSED, null);
        return new ShiftResult(obstacle, closing, null, List.of(), null);
    }

    /** BR-22 trên các buổi thật sự diễn ra, kể cả Chủ nhật sang thứ Hai tuần sau. */
    private static boolean violatesRecovery(List<WeekSession> week, Set<String> nextMondayMuscles) {
        List<WeekSession> active = week.stream().filter(WeekSession::takesPlace).toList();
        for (WeekSession session : active) {
            if (session.date().getDayOfWeek() == DayOfWeek.SUNDAY
                    && !Collections.disjoint(session.muscles(), nextMondayMuscles)) {
                return true;
            }
            LocalDate tomorrow = session.date().plusDays(1);
            if (active.stream().anyMatch(other -> other.date().equals(tomorrow)
                    && !Collections.disjoint(session.muscles(), other.muscles()))) {
                return true;
            }
        }
        return false;
    }

    private static void requireValid(List<WeekSession> week, WeekSession missed, SessionStatusReason reason) {
        if (reason != SessionStatusReason.MISSED_SHIFT && reason != SessionStatusReason.HOLIDAY) {
            throw new IllegalArgumentException("Lùi lịch không dùng lý do " + reason);
        }
        if (!missed.isPlannedSelf()) {
            throw new IllegalArgumentException("Chỉ lùi buổi tự tập chưa diễn ra: " + missed.id());
        }
        LocalDate monday = mondayOf(missed.date());
        if (week.stream().anyMatch(session -> !mondayOf(session.date()).equals(monday))) {
            throw new IllegalArgumentException("Các buổi phải thuộc cùng một tuần");
        }
    }

    private static LocalDate mondayOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}

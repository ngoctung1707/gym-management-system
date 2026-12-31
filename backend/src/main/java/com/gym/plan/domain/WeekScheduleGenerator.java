package com.gym.plan.domain;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Các buổi của một tuần theo kế hoạch, đã xử lý ngày nghỉ (05 mục 5; BR-13, 15, 51). Java thuần, không lưu. */
public final class WeekScheduleGenerator {

    private WeekScheduleGenerator() {
    }

    /**
     * @param weekStart thứ Hai của tuần
     * @param planStart bỏ ngày trước mốc này
     * @param planEnd bỏ ngày sau mốc này
     * @param appointmentDates ngày đã có lịch PT {@code CONFIRMED}. Ngày vừa nghỉ vừa có lịch PT thì nơi gọi phải hủy
     *     lịch trước (BR-51) và không truyền ngày đó
     * @param nextMondayMuscles xem {@link WeekShiftCalculator#shift}
     * @return theo ngày; gồm cả buổi {@code RESCHEDULED}, {@code SKIPPED} do ngày nghỉ
     */
    public static List<GeneratedSession> generate(List<PlanDay> plan, LocalDate weekStart, LocalDate planStart,
            LocalDate planEnd, Set<LocalDate> closures, Set<LocalDate> appointmentDates,
            Set<String> nextMondayMuscles) {
        Map<String, Integer> orders = new HashMap<>();
        List<WeekSession> week = plan.stream()
                .map(day -> session(day, weekStart.plusDays(day.dayOfWeek() - 1), appointmentDates, orders))
                .filter(session -> !session.date().isBefore(planStart) && !session.date().isAfter(planEnd))
                .toList();

        // Từ ngày muộn về ngày sớm, để các buổi đầu tuần được giữ lại
        for (LocalDate closed : closures.stream().sorted(Comparator.reverseOrder()).toList()) {
            Optional<WeekSession> hit = week.stream()
                    .filter(session -> session.isPlannedSelf() && session.date().equals(closed)).findFirst();
            if (hit.isPresent()) {
                String id = hit.get().id();
                orders.put(id + "'", orders.get(id));
                week = WeekShiftCalculator
                        .shift(week, id, closures, SessionStatusReason.HOLIDAY, nextMondayMuscles)
                        .applyTo(week, id + "'");
            }
        }
        return week.stream()
                .sorted(Comparator.comparing(WeekSession::date).thenComparing(WeekSession::id))
                .map(session -> new GeneratedSession(orders.get(session.id()), session))
                .toList();
    }

    private static WeekSession session(
            PlanDay day, LocalDate date, Set<LocalDate> appointmentDates, Map<String, Integer> orders) {
        String id = "S" + day.order();
        orders.put(id, day.order());
        return new WeekSession(id, date,
                appointmentDates.contains(date) ? SessionType.WITH_TRAINER : SessionType.SELF,
                SessionStatus.PLANNED, null, day.muscles(), null);
    }

    /** @param dayOfWeek 1 = thứ Hai … 7 = Chủ nhật */
    public record PlanDay(int order, int dayOfWeek, Set<String> muscles) {
    }
}

package com.gym.plan.application;

import com.gym.config.GymCalendar;
import com.gym.plan.domain.GeneratedSession;
import com.gym.plan.domain.PlanStatus;
import com.gym.plan.domain.SessionStatus;
import com.gym.plan.domain.SessionStatusReason;
import com.gym.plan.domain.SplitSessionTemplate;
import com.gym.plan.domain.TrainingProfile;
import com.gym.plan.domain.TrainingProfileRepository;
import com.gym.plan.domain.WeekScheduleGenerator;
import com.gym.plan.domain.WeekScheduleGenerator.PlanDay;
import com.gym.plan.domain.WeekSession;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.plan.domain.WorkoutPlanSession;
import com.gym.plan.domain.WorkoutSession;
import com.gym.plan.domain.WorkoutSessionRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Buổi tập thật của từng tuần. Gọi trong transaction của nơi gọi, đã khóa {@code member}. Buổi tập, đổi bài, ghi hiệp làm
 * ở T1-11.
 */
@Service
class WorkoutSessionService {

    private final WorkoutSessionRepository sessions;
    private final TrainingProfileRepository profiles;
    private final GymCalendar calendar;

    WorkoutSessionService(
            WorkoutSessionRepository sessions, TrainingProfileRepository profiles, GymCalendar calendar) {
        this.sessions = sessions;
        this.profiles = profiles;
        this.calendar = calendar;
    }

    /**
     * Sinh buổi cho một tuần của kế hoạch đang chạy, chỉ từ hôm nay trở đi. Tuần đã sinh thì không làm gì, nên chạy lại
     * không tạo trùng và không tạo lại buổi đã cố ý bỏ.
     *
     * @param weekStart thứ Hai của tuần
     */
    void generateWeek(WorkoutPlan plan, LocalDate weekStart) {
        if (sessions.existsByPlanIdAndWeekStart(plan.id(), weekStart)) {
            return;
        }
        Map<Integer, WorkoutPlanSession> templates = plan.sessions().stream()
                .collect(Collectors.toMap(WorkoutPlanSession::sessionOrder, session -> session));
        List<GeneratedSession> week = week(plan, weekStart);
        Map<String, WorkoutSession> saved = new HashMap<>();
        // Buổi thay thế phải lưu sau buổi bị lỡ
        while (saved.size() < week.size()) {
            for (GeneratedSession generated : week) {
                WeekSession session = generated.session();
                if (!saved.containsKey(session.id())
                        && (session.fromId() == null || saved.containsKey(session.fromId()))) {
                    saved.put(session.id(), sessions.save(new WorkoutSession(plan,
                            templates.get(generated.planOrder()), weekStart, session, saved.get(session.fromId()))));
                }
            }
        }
        sessions.flush();
    }

    private List<GeneratedSession> week(WorkoutPlan plan, LocalDate weekStart) {
        LocalDate nextMonday = weekStart.plusWeeks(1);
        LocalDate from = later(plan.startDate(), calendar.today());
        LocalDate firstDay = later(weekStart, from);
        Set<LocalDate> closures = calendar.closedDates(weekStart, nextMonday);
        // Hội viên vừa bỏ một ngày rảnh mà chưa tạo kế hoạch mới: không xếp buổi vào ngày đó (BR-25)
        Set<Integer> available = profiles.findByMemberId(plan.memberId())
                .map(TrainingProfile::preferences)
                .map(preferences -> preferences.availableDays())
                .orElse(plan.availableDays());
        List<WorkoutPlanSession> templates = plan.sessions().stream()
                .filter(session -> available.contains(session.dayOfWeek()))
                .toList();
        Set<String> tired = closures.contains(firstDay)
                ? Set.of() : trainedMusclesOn(plan.memberId(), firstDay.minusDays(1));

        return WeekScheduleGenerator.generate(
                templates.stream()
                        .map(session -> new PlanDay(session.sessionOrder(), session.dayOfWeek(), musclesOf(session)))
                        // Buổi trước đó thuộc kế hoạch cũ hoặc dãy ngày cũ nên có thể trùng nhóm cơ (BR-22)
                        .filter(day -> !weekStart.plusDays(day.dayOfWeek() - 1L).equals(firstDay)
                                || Collections.disjoint(day.muscles(), tired))
                        .toList(),
                weekStart,
                from,
                plan.endDate(),
                closures,
                // Ngày có lịch PT: T2-01 bổ sung.
                Set.of(),
                nextMonday.isAfter(plan.endDate()) || closures.contains(nextMonday)
                        ? Set.of()
                        : templates.stream().filter(session -> session.dayOfWeek() == 1)
                                .map(WorkoutSessionService::musclesOf).findFirst().orElse(Set.of()));
    }

    /** Nhóm cơ của buổi đã tập hoặc còn định tập trong ngày. */
    private Set<String> trainedMusclesOn(long memberId, LocalDate date) {
        return sessions.findByMemberIdAndScheduledDateAndStatusIn(
                        memberId, date, List.of(SessionStatus.PLANNED, SessionStatus.ATTENDED)).stream()
                .flatMap(session -> musclesOf(session.planSession()).stream())
                .collect(Collectors.toSet());
    }

    /** Thuật toán chỉ xét trùng hay không, nên dùng mã số thay cho mã chữ. */
    private static Set<String> musclesOf(WorkoutPlanSession session) {
        return musclesOf(session.template());
    }

    static Set<String> musclesOf(SplitSessionTemplate template) {
        return template.muscleGroupIds().stream().map(String::valueOf).collect(Collectors.toSet());
    }

    /** Buổi chưa tập của kế hoạch bị thay, từ ngày kế hoạch mới bắt đầu. Buổi trước đó giữ nguyên. */
    void skipReplaced(long planId, LocalDate from) {
        sessions.findByPlanIdAndStatusAndScheduledDateGreaterThanEqual(planId, SessionStatus.PLANNED, from)
                .forEach(session -> session.skip(SessionStatusReason.PLAN_REPLACED));
    }

    /**
     * Ngày rảnh vừa đổi: tuần này giữ nguyên, các tuần sau đã lỡ sinh thì sinh lại. Xảy ra khi áp dụng vào Chủ nhật, lúc đó
     * tuần sau được sinh ngay.
     */
    void regenerateLaterWeeks(WorkoutPlan plan) {
        LocalDate thisWeek = mondayOf(calendar.today());
        List<LocalDate> weeks = sessions.findWeeksAfter(plan.id(), thisWeek);
        if (!weeks.isEmpty()) {
            sessions.deleteWeeksAfter(plan.id(), thisWeek);
            weeks.forEach(week -> generateWeek(plan, week));
        }
    }

    /** Buổi sắp tới gần nhất của kế hoạch đang chạy, tính cả hôm nay và các tuần chưa sinh. */
    Optional<LocalDate> nextSessionDate(WorkoutPlan plan) {
        if (plan.status() != PlanStatus.ACTIVE) {
            return Optional.empty();
        }
        LocalDate today = calendar.today();
        Optional<LocalDate> planned = sessions.findNextDate(plan.id(), today);
        LocalDate week = mondayOf(later(plan.startDate(), today));
        while (planned.isEmpty() && !week.isAfter(plan.endDate())) {
            if (!sessions.existsByPlanIdAndWeekStart(plan.id(), week)) {
                planned = week(plan, week).stream()
                        .map(GeneratedSession::session)
                        .filter(session -> session.status() == SessionStatus.PLANNED)
                        .map(WeekSession::date)
                        .min(LocalDate::compareTo);
            }
            week = week.plusWeeks(1);
        }
        return planned;
    }

    static LocalDate mondayOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    static LocalDate later(LocalDate one, LocalDate other) {
        return one.isAfter(other) ? one : other;
    }
}

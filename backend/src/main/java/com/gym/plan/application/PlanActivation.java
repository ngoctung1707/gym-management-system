package com.gym.plan.application;

import com.gym.config.GymCalendar;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.plan.domain.PlanStatus;
import com.gym.plan.domain.TrainingPreferences;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.plan.domain.WorkoutPlanRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/**
 * Đưa kế hoạch vào chạy: thay kế hoạch cũ rồi sinh lịch tuần đầu. Dùng khi hội viên tự áp dụng và khi PT duyệt. Gọi trong
 * transaction của nơi gọi, đã khóa {@code member}.
 */
@Component
class PlanActivation {

    private final WorkoutPlanRepository plans;
    private final WorkoutSessionService sessions;
    private final SettingService settings;
    private final GymCalendar calendar;
    private final Clock clock;

    PlanActivation(
            WorkoutPlanRepository plans,
            WorkoutSessionService sessions,
            SettingService settings,
            GymCalendar calendar,
            Clock clock) {
        this.plans = plans;
        this.sessions = sessions;
        this.settings = settings;
        this.calendar = calendar;
        this.clock = clock;
    }

    /** @param start ngày đầu tiên của kế hoạch, thường là ngày mai */
    void activate(WorkoutPlan plan, LocalDate start) {
        replaceCurrent(plan.memberId(), start);
        plan.activate(start, weeks(), clock.instant());
        begin(plan);
    }

    /**
     * @param reviewerUserId tài khoản của PT duyệt
     * @param preferences hồ sơ tập hiện tại
     */
    void approve(WorkoutPlan plan, long reviewerUserId, TrainingPreferences preferences, LocalDate start,
            Instant reviewedAt) {
        replaceCurrent(plan.memberId(), start);
        plan.approve(reviewerUserId, preferences, start, weeks(), reviewedAt);
        begin(plan);
    }

    private void replaceCurrent(long memberId, LocalDate start) {
        plans.findByMemberIdAndStatus(memberId, PlanStatus.ACTIVE).forEach(old -> {
            old.archive(clock.instant());
            sessions.skipReplaced(old.id(), start);
        });
        // ux_workout_plan_active kiểm tra từng câu lệnh: kế hoạch cũ phải xuống CSDL trước
        plans.flush();
    }

    private void begin(WorkoutPlan plan) {
        plans.flush();
        sessions.generateWeek(plan, WorkoutSessionService.mondayOf(
                WorkoutSessionService.later(plan.startDate(), calendar.today())));
    }

    private int weeks() {
        return settings.getInt(SettingKey.PLAN_CYCLE_WEEKS);
    }
}

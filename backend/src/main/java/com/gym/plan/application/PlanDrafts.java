package com.gym.plan.application;

import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.plan.domain.PlanSource;
import com.gym.plan.domain.PlanStatus;
import com.gym.plan.domain.SelectedExercise;
import com.gym.plan.domain.SessionDurationEstimator;
import com.gym.plan.domain.SplitOption;
import com.gym.plan.domain.TrainingGoalRepository;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.plan.domain.WorkoutPlanRepository;
import com.gym.plan.domain.WorkoutSplit;
import com.gym.plan.domain.WorkoutSplitRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

/** Lưu và dọn bản nháp. Gọi trong transaction của nơi gọi, đã khóa {@code member}. */
@Component
class PlanDrafts {

    private final WorkoutPlanRepository plans;
    private final TrainingGoalRepository goals;
    private final WorkoutSplitRepository splits;
    private final SettingService settings;
    private final Clock clock;

    PlanDrafts(
            WorkoutPlanRepository plans,
            TrainingGoalRepository goals,
            WorkoutSplitRepository splits,
            SettingService settings,
            Clock clock) {
        this.plans = plans;
        this.goals = goals;
        this.splits = splits;
        this.settings = settings;
        this.clock = clock;
    }

    /**
     * Mỗi hội viên chỉ giữ một bản nháp, nên bản cũ được lưu trữ.
     *
     * @param selection bài của từng buổi, đã qua {@code PlanValidator}
     */
    WorkoutPlan replace(Owner owner, Planning planning, SplitOption option, long assessmentId,
            List<List<SelectedExercise>> selection, PlanSource source, Instant createdAt) {
        plans.findByMemberIdAndStatus(owner.memberId(), PlanStatus.DRAFT)
                .forEach(old -> old.archive(clock.instant()));
        long splitId = planning.splits().get(option.split().code()).id();
        WorkoutSplit split = splits.findById(splitId).orElseThrow();
        WorkoutPlan plan = new WorkoutPlan(
                owner.memberId(),
                goals.findById(planning.preferences().goalId()).orElseThrow(),
                split,
                assessmentId,
                planning.preferences(),
                source,
                owner.userId(),
                createdAt);
        for (int i = 0; i < selection.size(); i++) {
            plan.addSession(
                    option.sessions().get(i).dayOfWeek(),
                    SessionDurationEstimator.estimateMinutes(selection.get(i), planning.exercises()),
                    selection.get(i));
        }
        return plans.save(plan);
    }

    /**
     * Hết phân công PT khi còn chờ duyệt (UC-PLAN-07, E1). Trong lúc chờ mà hội viên đã tạo nháp khác thì giữ bản tạo sau
     * đó, vì mỗi hội viên chỉ giữ một bản nháp.
     */
    void takeBackPending(long memberId) {
        boolean hasNewerDraft = !plans.findByMemberIdAndStatus(memberId, PlanStatus.DRAFT).isEmpty();
        plans.findByMemberIdAndStatus(memberId, PlanStatus.PENDING_REVIEW).forEach(plan -> {
            plan.returnToDraft(clock.instant());
            if (hasNewerDraft) {
                plan.archive(clock.instant());
            }
        });
    }

    boolean isExpired(WorkoutPlan draft) {
        return draft.isExpiredDraft(timeToLive(), clock.instant());
    }

    List<Long> membersWithExpired() {
        return plans.findMembersWithDraftBefore(clock.instant().minus(timeToLive()));
    }

    boolean archiveExpired(long memberId) {
        List<WorkoutPlan> expired = plans.findByMemberIdAndStatus(memberId, PlanStatus.DRAFT).stream()
                .filter(this::isExpired).toList();
        expired.forEach(plan -> plan.archive(clock.instant()));
        return !expired.isEmpty();
    }

    private Duration timeToLive() {
        return Duration.ofHours(settings.getInt(SettingKey.PLAN_DRAFT_TTL_HOURS));
    }

    record Owner(long memberId, long userId) {
    }
}

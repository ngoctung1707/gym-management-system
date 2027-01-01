package com.gym.plan.application;

import com.gym.body.AssessmentInfo;
import com.gym.body.BodyApi;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.exercise.ExerciseApi;
import com.gym.exercise.MuscleGroupInfo;
import com.gym.plan.domain.PlanImpact;
import com.gym.plan.domain.PlanImpactCalculator.Change;
import com.gym.plan.domain.PlanStatus;
import com.gym.plan.domain.TrainingGoal;
import com.gym.plan.domain.TrainingGoalRepository;
import com.gym.plan.domain.TrainingPreferences;
import com.gym.plan.domain.TrainingProfile;
import com.gym.plan.domain.TrainingProfileRepository;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.plan.domain.WorkoutPlanRepository;
import com.gym.profile.ProfileApi;
import com.gym.profile.TrainerAssignments;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Mục tiêu tập và hồ sơ tập của chính người đang đăng nhập (UC-PLAN-01). */
@Service
public class TrainingProfileService {

    private final TrainingGoalRepository goals;
    private final TrainingProfileRepository trainingProfiles;
    private final WorkoutPlanRepository plans;
    private final PlanChecker checker;
    private final WorkoutSessionService sessions;
    private final ExerciseApi exercises;
    private final BodyApi body;
    private final ProfileApi profiles;
    private final TrainerAssignments assignments;
    private final Clock clock;

    TrainingProfileService(
            TrainingGoalRepository goals,
            TrainingProfileRepository trainingProfiles,
            WorkoutPlanRepository plans,
            PlanChecker checker,
            WorkoutSessionService sessions,
            ExerciseApi exercises,
            BodyApi body,
            ProfileApi profiles,
            TrainerAssignments assignments,
            Clock clock) {
        this.goals = goals;
        this.trainingProfiles = trainingProfiles;
        this.plans = plans;
        this.checker = checker;
        this.sessions = sessions;
        this.exercises = exercises;
        this.body = body;
        this.profiles = profiles;
        this.assignments = assignments;
        this.clock = clock;
    }

    /** Mọi mục tiêu đang dùng. Điều kiện chọn và gợi ý chỉ xét với hội viên (BR-24, 32). */
    @Transactional(readOnly = true)
    public List<TrainingGoalView> goals(long userId) {
        Optional<Long> memberId = profiles.findMemberId(userId);
        boolean restricted = memberId.isPresent() && !hasTrainer(memberId.get());
        Map<String, String> suggested = memberId.flatMap(body::currentAssessment)
                .map(AssessmentInfo::suggestedGoals).orElse(Map.of());
        return goals.findByActiveTrueOrderBySortOrderAscIdAsc().stream()
                .map(goal -> new TrainingGoalView(
                        goal.id(),
                        goal.code(),
                        goal.name(),
                        goal.description(),
                        goal.requiresTrainer(),
                        !(restricted && goal.requiresTrainer()),
                        suggested.containsKey(goal.code()),
                        suggested.get(goal.code())))
                .toList();
    }

    /** @throws BusinessException {@code NOT_FOUND} khi chưa khai */
    @Transactional(readOnly = true)
    public TrainingProfileView get(long userId) {
        return of(memberOf(userId));
    }

    /** Nơi gọi phải kiểm tra người xem có quyền. */
    TrainingProfileView of(long memberId) {
        TrainingProfile profile = trainingProfiles.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        return view(profile, activePlan(memberId)
                .map(plan -> checker.compare(plan, profile.preferences()).impact())
                .orElse(PlanImpact.NONE));
    }

    /**
     * Lưu hồ sơ. Kế hoạch đang chạy chỉ cần dời ngày thì dời luôn, áp dụng từ tuần sau (BR-25).
     *
     * @throws BusinessException {@code BODY_METRIC_REQUIRED}, {@code GOAL_REQUIRES_TRAINER}
     */
    @Transactional
    public TrainingProfileView save(long userId, TrainingPreferences preferences) {
        long memberId = memberOf(userId);
        profiles.lockMember(memberId);
        if (!body.hasMetrics(memberId)) {
            throw new BusinessException(ErrorCode.BODY_METRIC_REQUIRED);
        }
        TrainingGoal goal = goals.findById(preferences.goalId()).filter(TrainingGoal::isActive)
                .orElseThrow(() -> BusinessException.invalidField("goalId", "Mục tiêu không tồn tại"));
        if (goal.requiresTrainer() && !hasTrainer(memberId)) {
            throw new BusinessException(ErrorCode.GOAL_REQUIRES_TRAINER);
        }
        if (!exercises.muscleGroups().stream().map(MuscleGroupInfo::id).collect(Collectors.toSet())
                .containsAll(preferences.focusMuscleGroupIds())) {
            throw BusinessException.invalidField("focusMuscleGroupIds", "Có nhóm cơ không tồn tại");
        }

        Optional<TrainingProfile> existing = trainingProfiles.findByMemberId(memberId);
        existing.ifPresent(profile -> profile.update(preferences, clock.instant()));
        TrainingProfile profile = existing.orElseGet(() ->
                trainingProfiles.save(new TrainingProfile(memberId, preferences, clock.instant())));
        return view(profile, activePlan(memberId).map(plan -> adjust(plan, preferences)).orElse(PlanImpact.NONE));
    }

    private PlanImpact adjust(WorkoutPlan plan, TrainingPreferences preferences) {
        Change change = checker.compare(plan, preferences);
        switch (change.impact()) {
            case NONE -> plan.acceptAvailableDays(preferences.availableDays());
            case DAYS_CHANGED_NEXT_WEEK -> plan.moveTrainingDays(change.days(), preferences.availableDays());
            // Kế hoạch cũ vẫn chạy tới khi có kế hoạch mới, chỉ không xếp buổi vào ngày không còn rảnh
            case NEW_PLAN_NEEDED -> { }
        }
        sessions.regenerateLaterWeeks(plan);
        return change.impact();
    }

    private TrainingProfileView view(TrainingProfile profile, PlanImpact impact) {
        TrainingPreferences preferences = profile.preferences();
        return new TrainingProfileView(
                GoalRef.of(goals.findById(preferences.goalId()).orElseThrow()),
                preferences.level(),
                preferences.availableDays().stream().sorted().toList(),
                preferences.maxSessionMinutes(),
                preferences.injuredRegions().stream().sorted().toList(),
                exercises.muscleGroups().stream()
                        .filter(muscle -> preferences.focusMuscleGroupIds().contains(muscle.id())).toList(),
                preferences.note(),
                profile.updatedAt(),
                impact);
    }

    private Optional<WorkoutPlan> activePlan(long memberId) {
        return plans.findByMemberIdAndStatus(memberId, PlanStatus.ACTIVE).stream().findFirst();
    }

    private boolean hasTrainer(long memberId) {
        return assignments.currentTrainer(memberId).isPresent();
    }

    private long memberOf(long userId) {
        return profiles.findMemberId(userId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }
}

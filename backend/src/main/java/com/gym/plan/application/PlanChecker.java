package com.gym.plan.application;

import com.gym.body.AssessmentInfo;
import com.gym.body.BodyApi;
import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseApi;
import com.gym.exercise.ExerciseInfo;
import com.gym.exercise.ImpactLevel;
import com.gym.plan.domain.CandidateFilter;
import com.gym.plan.domain.PlanImpact;
import com.gym.plan.domain.PlanImpactCalculator;
import com.gym.plan.domain.PlanImpactCalculator.Change;
import com.gym.plan.domain.PlanImpactCalculator.CurrentPlan;
import com.gym.plan.domain.PlanImpactCalculator.Wishes;
import com.gym.plan.domain.TrainingGoal;
import com.gym.plan.domain.TrainingGoalRepository;
import com.gym.plan.domain.TrainingPreferences;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.plan.domain.WorkoutPlanExercise;
import com.gym.plan.domain.WorkoutPlanSession;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** So kế hoạch đã lưu với hồ sơ tập và danh mục hiện tại. Gọi trong transaction của nơi gọi. */
@Component
class PlanChecker {

    private final PlanningReader reader;
    private final TrainingGoalRepository goals;
    private final ExerciseApi exercises;
    private final BodyApi body;

    PlanChecker(PlanningReader reader, TrainingGoalRepository goals, ExerciseApi exercises, BodyApi body) {
        this.reader = reader;
        this.goals = goals;
        this.exercises = exercises;
        this.body = body;
    }

    /** BR-25. */
    Change compare(WorkoutPlan plan, TrainingPreferences preferences) {
        return compare(plan, preferences, exercisesOf(plan), maxImpactOf(plan.memberId()));
    }

    /**
     * Bản nháp không còn áp dụng được: hồ sơ đã đổi, hoặc có bài nay chống chỉ định, vượt mức va đập, đã ẩn hay thiếu
     * thiết bị. Mức va đập được nới thì nháp vẫn dùng được. Lý do PT ghi không có tác dụng ở đây: nháp quay về từ lúc chờ
     * duyệt thì không còn PT chịu trách nhiệm.
     */
    boolean isOutdated(WorkoutPlan draft, TrainingPreferences preferences) {
        List<ExerciseInfo> used = exercisesOf(draft);
        ImpactLevel maxImpact = maxImpactOf(draft.memberId());
        CandidateFilter filter = new CandidateFilter(preferences.injuredRegions(), maxImpact);
        return !used.stream().map(PlanningReader::factsOf).allMatch(filter::isAllowed)
                || compare(draft, preferences, used, maxImpact).impact() != PlanImpact.NONE;
    }

    private Change compare(
            WorkoutPlan plan, TrainingPreferences preferences, List<ExerciseInfo> used, ImpactLevel maxImpact) {
        List<WorkoutPlanSession> sessions = plan.sessions();
        CurrentPlan current = new CurrentPlan(
                plan.goal().code(),
                plan.level(),
                plan.split().code(),
                sessions.stream().map(WorkoutPlanSession::dayOfWeek).toList(),
                plan.availableDays(),
                sessions.stream().mapToInt(WorkoutPlanSession::estimatedMinutes).max().orElse(0),
                plan.maxSessionMinutes(),
                contraindicationsOf(plan, used),
                plan.isReviewed());
        Wishes wishes = new Wishes(
                goals.findById(preferences.goalId()).map(TrainingGoal::code).orElseThrow(),
                preferences.level(),
                preferences.availableDays(),
                preferences.maxSessionMinutes(),
                preferences.injuredRegions());
        return PlanImpactCalculator.compare(current, wishes, () -> reader.read(preferences, maxImpact).options());
    }

    /** Bài PT giữ có lý do: chỉ tính vùng hội viên khai sau lúc duyệt. */
    private static Set<BodyRegion> contraindicationsOf(WorkoutPlan plan, List<ExerciseInfo> used) {
        Set<Long> kept = plan.isReviewed()
                ? plan.sessions().stream()
                        .flatMap(session -> session.exercises().stream())
                        .filter(exercise -> exercise.overrideReason() != null)
                        .map(WorkoutPlanExercise::exerciseId)
                        .collect(Collectors.toSet())
                : Set.of();
        Set<BodyRegion> known = plan.injuredRegions();
        return used.stream()
                .flatMap(exercise -> exercise.contraindications().stream()
                        .filter(region -> !kept.contains(exercise.id()) || !known.contains(region)))
                .collect(Collectors.toSet());
    }

    private List<ExerciseInfo> exercisesOf(WorkoutPlan plan) {
        return exercises.find(plan.sessions().stream()
                .flatMap(session -> session.exercises().stream())
                .map(WorkoutPlanExercise::exerciseId)
                .collect(Collectors.toSet()));
    }

    /** Hồ sơ chỉ lưu được khi đã có chỉ số, nên không có đánh giá là trường hợp không xảy ra. */
    private ImpactLevel maxImpactOf(long memberId) {
        return body.currentAssessment(memberId).map(AssessmentInfo::maxImpactLevel).orElse(ImpactLevel.HIGH);
    }
}

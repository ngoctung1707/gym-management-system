package com.gym.plan.domain;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.ImpactLevel;
import com.gym.plan.domain.PlanIssue.Code;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Kiểm tra bản PT soạn hoặc sửa (UC-PLAN-06, 07; cột "Trainer soạn" ở 05 mục 7.1). Luôn so với hồ sơ hiện tại của học
 * viên. Java thuần.
 */
public final class TrainerPlanChecker {

    private static final int DAYS_PER_WEEK = 7;

    private TrainerPlanChecker() {
    }

    /**
     * @param sessions theo thứ tự buổi, không có hai buổi cùng ngày; mọi bài đã qua {@link PlanValidator#isValidTarget}
     * @param exercises phải có đủ mọi bài trong {@code sessions}
     */
    public static Result check(List<Session> sessions, Limits limits, Map<Long, ExerciseFacts> exercises) {
        List<PlanIssue> issues = new ArrayList<>();
        if (limits.profileChanged()) {
            issues.add(PlanIssue.ofPlan(Code.PROFILE_CHANGED));
        }
        if (limits.measurementStale()) {
            issues.add(PlanIssue.ofPlan(Code.MEASUREMENT_STALE));
        }
        List<Integer> minutes = new ArrayList<>();
        for (int i = 0; i < sessions.size(); i++) {
            EditedSession session = sessions.get(i).content();
            minutes.add(SessionDurationEstimator.estimateMinutes(session.targets(), exercises));
            addSessionIssues(issues, i + 1, session, minutes.getLast(), limits, exercises);
        }
        addNeighbourIssues(issues, sessions, exercises);
        issues.sort(Comparator.comparing(PlanIssue::severity));
        return new Result(issues, minutes);
    }

    private static void addSessionIssues(List<PlanIssue> issues, int order, EditedSession session, int minutes,
            Limits limits, Map<Long, ExerciseFacts> exercises) {
        if (!limits.availableDays().contains(session.dayOfWeek())) {
            issues.add(PlanIssue.ofSession(IssueSeverity.BLOCKING, Code.REST_DAY_LOCKED, order));
        }
        for (EditedExercise item : session.exercises()) {
            ExerciseFacts exercise = exercises.get(item.target().exerciseId());
            IssueSeverity severity =
                    item.overrideReason() == null ? IssueSeverity.NEEDS_REASON : IssueSeverity.WARNING;
            if (!exercise.available()) {
                issues.add(PlanIssue.ofExercise(
                        IssueSeverity.BLOCKING, Code.EXERCISE_UNAVAILABLE, order, exercise.id()));
            }
            if (limits.isContraindicated(exercise)) {
                issues.add(PlanIssue.ofExercise(severity, Code.CONTRAINDICATED, order, exercise.id()));
            }
            if (limits.isTooHard(exercise)) {
                issues.add(PlanIssue.ofExercise(severity, Code.IMPACT_TOO_HIGH, order, exercise.id()));
            }
        }
        if (minutes > limits.maxSessionMinutes()) {
            issues.add(PlanIssue.ofSession(IssueSeverity.WARNING, Code.DURATION_EXCEEDED, order));
        }
        int count = session.exercises().size();
        if (count < PlanValidator.MIN_EXERCISES || count > PlanValidator.MAX_EXERCISES) {
            issues.add(PlanIssue.ofSession(IssueSeverity.WARNING, Code.EXERCISE_COUNT, order));
        }
    }

    /** Hai buổi ở hai ngày liền kề, xét theo vòng tuần nên Chủ nhật liền với thứ Hai (BR-22). */
    private static void addNeighbourIssues(
            List<PlanIssue> issues, List<Session> sessions, Map<Long, ExerciseFacts> exercises) {
        for (int i = 0; i < sessions.size(); i++) {
            int tomorrow = sessions.get(i).content().dayOfWeek() % DAYS_PER_WEEK + 1;
            for (int j = 0; j < sessions.size(); j++) {
                if (sessions.get(j).content().dayOfWeek() != tomorrow) {
                    continue;
                }
                if (!Collections.disjoint(sessions.get(i).muscles(), sessions.get(j).muscles())) {
                    issues.add(PlanIssue.between(IssueSeverity.BLOCKING, Code.RECOVERY_CONFLICT, i + 1, j + 1));
                } else if (!Collections.disjoint(
                        primaryMuscles(sessions.get(i), exercises), primaryMuscles(sessions.get(j), exercises))) {
                    issues.add(PlanIssue.between(IssueSeverity.WARNING, Code.MUSCLE_OVERLAP, i + 1, j + 1));
                }
            }
        }
    }

    private static Set<String> primaryMuscles(Session session, Map<Long, ExerciseFacts> exercises) {
        return session.content().targets().stream()
                .flatMap(item -> exercises.get(item.exerciseId()).primaryMuscles().stream())
                .collect(Collectors.toSet());
    }

    /** @param muscles nhóm cơ của buổi mẫu */
    public record Session(Set<String> muscles, EditedSession content) {
    }

    /**
     * Giới hạn theo hồ sơ tập và thể trạng hiện tại.
     *
     * @param profileChanged đã đổi mục tiêu hoặc trình độ sau khi gửi kế hoạch
     * @param measurementStale chỉ số cơ thể đã quá hạn dùng
     */
    public record Limits(
            Set<Integer> availableDays,
            int maxSessionMinutes,
            Set<BodyRegion> injuredRegions,
            ImpactLevel maxImpactLevel,
            boolean profileChanged,
            boolean measurementStale) {

        /** Bài PT chỉ giữ được khi ghi lý do. */
        public boolean needsReason(ExerciseFacts exercise) {
            return isContraindicated(exercise) || isTooHard(exercise);
        }

        private boolean isContraindicated(ExerciseFacts exercise) {
            return !Collections.disjoint(exercise.contraindications(), injuredRegions);
        }

        private boolean isTooHard(ExerciseFacts exercise) {
            return exercise.impactLevel().compareTo(maxImpactLevel) > 0;
        }

        /** Không in chấn thương: đây là dữ liệu sức khỏe. */
        @Override
        public String toString() {
            return "Limits[]";
        }
    }

    /**
     * @param issues nặng trước, rồi theo thứ tự buổi
     * @param estimatedMinutes thời lượng của từng buổi
     */
    public record Result(List<PlanIssue> issues, List<Integer> estimatedMinutes) {

        public Result {
            issues = List.copyOf(issues);
            estimatedMinutes = List.copyOf(estimatedMinutes);
        }

        public boolean canSave() {
            return issues.stream().allMatch(issue -> issue.severity() == IssueSeverity.WARNING);
        }
    }
}

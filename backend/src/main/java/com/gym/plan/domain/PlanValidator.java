package com.gym.plan.domain;

import com.gym.exercise.MeasurementType;
import com.gym.plan.domain.PlanViolation.Code;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Kiểm tra kết quả chọn bài của AI hoặc bộ quy tắc (05 mục 7.4; BR-18, 30, 53). Java thuần. */
public final class PlanValidator {

    static final int MIN_EXERCISES = 3;
    static final int MAX_EXERCISES = 10;

    private PlanValidator() {
    }

    /**
     * @param selection mỗi buổi là danh sách bài theo thứ tự; có thể chứa mã bài không có thật
     * @param exercises mọi bài đã biết, theo mã
     * @return rỗng khi hợp lệ
     */
    public static List<PlanViolation> validate(List<List<SelectedExercise>> selection,
            ExerciseSelectionRequest request, Map<Long, ExerciseFacts> exercises) {
        if (selection.size() != request.sessions().size()) {
            return List.of(PlanViolation.ofPlan(Code.SESSION_COUNT_MISMATCH));
        }
        List<PlanViolation> violations = new ArrayList<>();
        for (int i = 0; i < selection.size(); i++) {
            violations.addAll(validateSession(i + 1, selection.get(i), request.sessions().get(i),
                    request.maxSessionMinutes()));
        }
        for (String muscle : request.focusMuscles()) {
            if (isFocusMissed(muscle, selection, request.sessions(), exercises)) {
                violations.add(PlanViolation.ofMuscle(Code.FOCUS_NOT_COVERED, muscle));
            }
        }
        return violations;
    }

    private static List<PlanViolation> validateSession(int number, List<SelectedExercise> items,
            ExerciseSelectionRequest.Session session, int maxMinutes) {
        Map<Long, ExerciseFacts> allowed = session.candidates().stream()
                .collect(Collectors.toMap(ExerciseFacts::id, exercise -> exercise));
        List<PlanViolation> violations = new ArrayList<>();
        for (SelectedExercise item : items) {
            ExerciseFacts exercise = allowed.get(item.exerciseId());
            if (exercise == null) {
                violations.add(PlanViolation.ofExercise(Code.EXERCISE_NOT_ALLOWED, number, item.exerciseId()));
            } else if (!hasValidTarget(item, exercise.measurementType())) {
                violations.add(PlanViolation.ofExercise(Code.INVALID_TARGET, number, item.exerciseId()));
            }
        }
        boolean measurable = violations.isEmpty();
        Set<Long> distinct = items.stream().map(SelectedExercise::exerciseId).collect(Collectors.toSet());
        if (distinct.size() != items.size()) {
            violations.add(PlanViolation.ofSession(Code.DUPLICATE_EXERCISE, number));
        }
        if (items.size() < MIN_EXERCISES || items.size() > MAX_EXERCISES) {
            violations.add(PlanViolation.ofSession(Code.EXERCISE_COUNT, number));
        }
        if (measurable && SessionDurationEstimator.estimateMinutes(items, allowed) > maxMinutes) {
            violations.add(PlanViolation.ofSession(Code.DURATION_EXCEEDED, number));
        }
        return violations;
    }

    /** Cùng miền giá trị với {@code ck_plan_exercise_target} và các ràng buộc của {@code workout_plan_exercise}. */
    private static boolean hasValidTarget(SelectedExercise item, MeasurementType measurement) {
        boolean target = switch (measurement) {
            case DURATION -> item.repMin() == null && item.repMax() == null
                    && isBetween(item.durationSeconds(), 5, 7200);
            case REPS -> item.durationSeconds() == null
                    && isBetween(item.repMax(), 1, 100) && isBetween(item.repMin(), 1, item.repMax());
        };
        return target && isBetween(item.sets(), 1, 10) && isBetween(item.restSeconds(), 0, 600);
    }

    private static boolean isBetween(Integer value, int min, int max) {
        return value != null && value >= min && value <= max;
    }

    /** Chỉ tính là thiếu khi có buổi phù hợp và buổi đó có bài ứng viên cho nhóm cơ này. */
    private static boolean isFocusMissed(String muscle, List<List<SelectedExercise>> selection,
            List<ExerciseSelectionRequest.Session> sessions, Map<Long, ExerciseFacts> exercises) {
        List<Integer> possible = IntStream.range(0, sessions.size())
                .filter(i -> sessions.get(i).template().muscles().contains(muscle)
                        && sessions.get(i).candidates().stream()
                                .anyMatch(exercise -> exercise.primaryMuscles().contains(muscle)))
                .boxed().toList();
        return !possible.isEmpty() && possible.stream()
                .flatMap(i -> selection.get(i).stream())
                .map(item -> exercises.get(item.exerciseId()))
                .noneMatch(exercise -> exercise != null && exercise.primaryMuscles().contains(muscle));
    }
}

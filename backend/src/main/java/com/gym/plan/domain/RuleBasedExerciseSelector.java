package com.gym.plan.domain;

import com.gym.exercise.Level;
import com.gym.plan.domain.RuleSelection.Failure;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bộ quy tắc chọn bài khi không dùng được AI (05 mục 7.5; BR-46). Java thuần, cùng đầu vào thì cùng kết quả.
 */
public final class RuleBasedExerciseSelector {

    /** Thứ tự ưu tiên khi không có nhóm cơ cần cải thiện. Phải đủ mọi nhóm cơ trong danh mục. */
    static final List<String> MUSCLE_ORDER = List.of("QUADS", "BACK", "CHEST", "HAMSTRINGS", "GLUTES", "SHOULDERS",
            "CORE", "TRICEPS", "BICEPS", "CALVES", "CARDIO");

    private static final int SETS_WHEN_SHORT_OF_TIME = 2;

    private final ExerciseSelectionRequest request;
    private final ExercisePrescription prescription;
    private final Set<String> focus;
    private final Map<Long, Integer> timesUsed = new HashMap<>();
    private final Set<String> trainedThisWeek = new HashSet<>();

    private RuleBasedExerciseSelector(ExerciseSelectionRequest request) {
        this.request = request;
        this.prescription =
                new ExercisePrescription(request.goal(), request.level(), request.maxSessionMinutes());
        this.focus = Set.copyOf(request.focusMuscles());
    }

    /** @throws IllegalArgumentException mục tiêu do PT soạn, như Thi đấu */
    public static RuleSelection select(ExerciseSelectionRequest request) {
        return new RuleBasedExerciseSelector(request).select();
    }

    private RuleSelection select() {
        List<List<SelectedExercise>> result = new ArrayList<>();
        for (ExerciseSelectionRequest.Session session : request.sessions()) {
            List<String> muscles = musclesInOrder(session.template().muscles());
            Draft draft = fill(session.candidates(), muscles);
            if (draft.size() < PlanValidator.MIN_EXERCISES) {
                draft = fillWithFewerSets(session.candidates(), muscles);
            }
            if (draft.size() < PlanValidator.MIN_EXERCISES) {
                return RuleSelection.failed(session.candidates().size() < PlanValidator.MIN_EXERCISES
                        ? Failure.NOT_ENOUGH_EXERCISES : Failure.CANNOT_FIT_DURATION);
            }
            draft.exercises.forEach(exercise -> {
                timesUsed.merge(exercise.id(), 1, Integer::sum);
                trainedThisWeek.addAll(exercise.primaryMuscles());
            });
            result.add(draft.inTrainingOrder());
        }
        return new RuleSelection(List.copyOf(result), null);
    }

    /** Nhóm cần cải thiện chưa tập trong tuần, rồi nhóm cần cải thiện khác, rồi các nhóm còn lại. */
    private List<String> musclesInOrder(Set<String> sessionMuscles) {
        return MUSCLE_ORDER.stream()
                .filter(sessionMuscles::contains)
                .sorted(Comparator.comparingInt((String muscle) ->
                        !focus.contains(muscle) ? 2 : trainedThisWeek.contains(muscle) ? 1 : 0))
                .toList();
    }

    /** Vòng 1: mỗi nhóm cơ chưa có bài chính một bài. Vòng 2: thêm tới khi hết giờ hoặc đủ 10 bài. */
    private Draft fill(List<ExerciseFacts> candidates, List<String> muscles) {
        Draft draft = new Draft(candidates, Integer.MAX_VALUE, PlanValidator.MAX_EXERCISES);
        for (String muscle : muscles) {
            if (!draft.covers(muscle)) {
                draft.tryAdd(muscle);
            }
        }
        draft.repeatUntilFull(muscles);
        return draft;
    }

    /** Làm lại với ít hiệp hơn, dừng ngay khi đủ số bài tối thiểu. */
    private Draft fillWithFewerSets(List<ExerciseFacts> candidates, List<String> muscles) {
        Draft draft = new Draft(candidates, SETS_WHEN_SHORT_OF_TIME, PlanValidator.MIN_EXERCISES);
        draft.repeatUntilFull(muscles);
        return draft;
    }

    /** Ít dùng trong tuần → yêu thích → phức hợp → độ khó gần trình độ → mã nhỏ. */
    private Comparator<ExerciseFacts> preference() {
        Level level = request.level();
        return Comparator.comparingInt((ExerciseFacts exercise) -> timesUsed.getOrDefault(exercise.id(), 0))
                .thenComparing(exercise -> !request.favoriteExerciseIds().contains(exercise.id()))
                .thenComparing(exercise -> !exercise.isCompound())
                .thenComparingInt(exercise -> exercise.distanceFrom(level))
                .thenComparingLong(ExerciseFacts::id);
    }

    /** Buổi đang soạn. */
    private final class Draft {

        private final List<ExerciseFacts> candidates;
        private final int maxSets;
        private final int maxExercises;
        private final List<ExerciseFacts> exercises = new ArrayList<>();
        private final Map<Long, SelectedExercise> items = new HashMap<>();
        private int seconds = SessionDurationEstimator.WARM_UP_SECONDS;

        Draft(List<ExerciseFacts> candidates, int maxSets, int maxExercises) {
            this.candidates = candidates.stream().sorted(preference()).toList();
            this.maxSets = maxSets;
            this.maxExercises = maxExercises;
        }

        int size() {
            return exercises.size();
        }

        boolean covers(String muscle) {
            return exercises.stream().anyMatch(exercise -> exercise.primaryMuscles().contains(muscle));
        }

        void repeatUntilFull(List<String> muscles) {
            boolean added = true;
            while (added) {
                added = false;
                for (String muscle : muscles) {
                    added |= tryAdd(muscle);
                }
            }
        }

        /** Thêm bài tốt nhất của nhóm cơ còn vừa thời lượng; bài quá giờ thì thử bài kế. */
        boolean tryAdd(String muscle) {
            if (size() >= maxExercises) {
                return false;
            }
            for (ExerciseFacts exercise : candidates) {
                if (!exercise.primaryMuscles().contains(muscle) || items.containsKey(exercise.id())) {
                    continue;
                }
                SelectedExercise item = prescription.prescribe(exercise).withSetsAtMost(maxSets);
                int total = seconds + SessionDurationEstimator.seconds(item, exercise);
                if (SessionDurationEstimator.toMinutes(total) <= request.maxSessionMinutes()) {
                    exercises.add(exercise);
                    items.put(exercise.id(), item);
                    seconds = total;
                    return true;
                }
            }
            return false;
        }

        /** Bài của nhóm cần cải thiện trước, rồi bài phức hợp, rồi bài đơn khớp. */
        List<SelectedExercise> inTrainingOrder() {
            return exercises.stream()
                    .sorted(Comparator.comparing((ExerciseFacts exercise) -> !exercise.trainsAny(focus))
                            .thenComparing(exercise -> !exercise.isCompound()))
                    .map(exercise -> items.get(exercise.id()))
                    .toList();
        }
    }
}

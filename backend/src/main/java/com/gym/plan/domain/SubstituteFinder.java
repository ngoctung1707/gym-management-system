package com.gym.plan.domain;

import com.gym.exercise.Level;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Bài thay thế trong buổi (05 mục 8; BR-17, 20). Java thuần. */
public final class SubstituteFinder {

    private SubstituteFinder() {
    }

    /**
     * @param original bài gốc trong kế hoạch, kể cả khi buổi đang dùng bài đã đổi
     * @param inSession mã các bài đang có trong buổi
     * @param trained mã các bài hội viên đã từng tập
     * @return bài phù hợp nhất đứng đầu
     */
    public static List<ExerciseFacts> find(ExerciseFacts original, Collection<ExerciseFacts> exercises,
            Set<Long> inSession, CandidateFilter filter, Level level, Set<Long> favorites, Set<Long> trained) {
        Set<String> muscles = allMuscles(original);
        return exercises.stream()
                .filter(exercise -> exercise.id() != original.id() && !inSession.contains(exercise.id()))
                .filter(filter::isAllowed)
                .filter(exercise -> exercise.trainsAny(original.primaryMuscles()))
                .filter(exercise -> exercise.measurementType() == original.measurementType())
                .sorted(Comparator.comparing((ExerciseFacts exercise) -> !isSameKind(exercise, original))
                        .thenComparing(exercise -> !favorites.contains(exercise.id()))
                        .thenComparing(exercise -> !trained.contains(exercise.id()))
                        .thenComparingInt(exercise -> exercise.distanceFrom(level))
                        .thenComparingLong(exercise ->
                                -allMuscles(exercise).stream().filter(muscles::contains).count())
                        .thenComparingLong(ExerciseFacts::id))
                .toList();
    }

    private static boolean isSameKind(ExerciseFacts exercise, ExerciseFacts original) {
        return exercise.category() == original.category() && exercise.mechanic() == original.mechanic();
    }

    private static Set<String> allMuscles(ExerciseFacts exercise) {
        Set<String> muscles = new HashSet<>(exercise.primaryMuscles());
        muscles.addAll(exercise.secondaryMuscles());
        return muscles;
    }
}

package com.gym.plan.domain;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** Lọc bài ứng viên (05 mục 7.1; BR-11, 16, 28, 52, 53). Java thuần. */
public final class CandidateFilter {

    private final Set<BodyRegion> injuredRegions;
    private final ImpactLevel maxImpactLevel;

    public CandidateFilter(Set<BodyRegion> injuredRegions, ImpactLevel maxImpactLevel) {
        this.injuredRegions = Set.copyOf(injuredRegions);
        this.maxImpactLevel = maxImpactLevel;
    }

    /** Điều kiện chung cho mọi chỗ hệ thống đưa bài tới hội viên. */
    public boolean isAllowed(ExerciseFacts exercise) {
        return exercise.available()
                && Collections.disjoint(exercise.contraindications(), injuredRegions)
                && exercise.impactLevel().compareTo(maxImpactLevel) <= 0;
    }

    /** Ứng viên khi hệ thống tự soạn: thêm điều kiện đúng loại buổi, đúng nhóm cơ, đúng sức. */
    public List<ExerciseFacts> forSession(
            SplitCatalog.Template template, Level level, Collection<ExerciseFacts> exercises) {
        return exercises.stream()
                .filter(this::isAllowed)
                .filter(exercise -> fitsCategory(template.category(), exercise.category()))
                .filter(exercise -> template.muscles().containsAll(exercise.primaryMuscles()))
                .filter(exercise -> level != Level.BEGINNER || exercise.difficulty() != Level.ADVANCED)
                .toList();
    }

    /**
     * Bỏ kiểu lịch có buổi dưới 3 bài ứng viên, rồi đặt lại kiểu đề xuất (BR-56). Không kiểu nào đủ bài thì giữ nguyên:
     * bước chọn bài sẽ báo {@code NOT_ENOUGH_EXERCISES}.
     */
    public SplitOptions keepUsable(SplitOptions options, Level level, Collection<ExerciseFacts> exercises) {
        List<SplitOption> usable = options.options().stream()
                .filter(option -> option.sessions().stream().allMatch(session ->
                        forSession(session.template(), level, exercises).size() >= PlanValidator.MIN_EXERCISES))
                .toList();
        if (usable.isEmpty()) {
            return options;
        }
        return new SplitOptions(options.requiresTrainer(), options.sessionCount(), usable.stream()
                .map(option -> new SplitOption(option.split(), option == usable.getFirst(), option.sessions()))
                .toList());
    }

    private static boolean fitsCategory(ExerciseCategory session, ExerciseCategory exercise) {
        return switch (session) {
            case STRENGTH, CARDIO -> exercise == session || exercise == ExerciseCategory.HYBRID;
            case HYBRID -> exercise != ExerciseCategory.RECOVERY;
            case RECOVERY -> exercise == ExerciseCategory.RECOVERY;
        };
    }
}

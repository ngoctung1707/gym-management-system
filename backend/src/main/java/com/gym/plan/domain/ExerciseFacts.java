package com.gym.plan.domain;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.exercise.MeasurementType;
import com.gym.exercise.Mechanic;
import java.util.Collections;
import java.util.Set;

/**
 * Những gì thuật toán cần biết về một bài tập.
 *
 * @param mechanic {@code null} với bài không phải {@code STRENGTH} mà người đăng bỏ trống
 * @param available đã {@code PUBLISHED} và mọi thiết bị còn trong danh mục (BR-11)
 */
public record ExerciseFacts(
        long id,
        ExerciseCategory category,
        Mechanic mechanic,
        Level difficulty,
        ImpactLevel impactLevel,
        MeasurementType measurementType,
        boolean perSide,
        Set<String> primaryMuscles,
        Set<String> secondaryMuscles,
        Set<BodyRegion> contraindications,
        boolean available) {

    public ExerciseFacts {
        primaryMuscles = Set.copyOf(primaryMuscles);
        secondaryMuscles = Set.copyOf(secondaryMuscles);
        contraindications = Set.copyOf(contraindications);
    }

    boolean isCompound() {
        return mechanic == Mechanic.COMPOUND;
    }

    boolean trainsAny(Set<String> muscles) {
        return !Collections.disjoint(primaryMuscles, muscles);
    }

    /** Độ khó cách trình độ người tập mấy bậc. */
    int distanceFrom(Level level) {
        return Math.abs(difficulty.ordinal() - level.ordinal());
    }
}

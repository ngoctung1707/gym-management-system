package com.gym.exercise.application;

import com.gym.exercise.domain.ExerciseContent;
import com.gym.exercise.domain.MuscleGroup;
import java.util.List;

/** Nội dung bài kèm tên của nhóm cơ và thiết bị, nhóm cơ theo thứ tự của danh mục. */
public record ExerciseView(
        long id,
        ExerciseContent content,
        List<MuscleGroupView> primaryMuscles,
        List<MuscleGroupView> secondaryMuscles,
        List<String> equipmentNames) {

    public record MuscleGroupView(long id, String code, String name) {

        static MuscleGroupView of(MuscleGroup muscle) {
            return new MuscleGroupView(muscle.id(), muscle.code(), muscle.name());
        }
    }
}

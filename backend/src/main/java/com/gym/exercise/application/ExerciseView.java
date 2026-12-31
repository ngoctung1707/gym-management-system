package com.gym.exercise.application;

import com.gym.config.FileStorage;
import com.gym.exercise.ExerciseSummary;
import com.gym.exercise.MuscleGroupInfo;
import com.gym.exercise.domain.ExerciseContent;
import java.util.List;

/** Nội dung bài kèm tên của nhóm cơ và thiết bị, nhóm cơ theo thứ tự của danh mục. */
public record ExerciseView(
        long id,
        ExerciseContent content,
        List<MuscleGroupInfo> primaryMuscles,
        List<MuscleGroupInfo> secondaryMuscles,
        List<String> equipmentNames) {

    public ExerciseSummary summary() {
        return new ExerciseSummary(
                id,
                content.name(),
                content.nameVi(),
                content.category(),
                content.mechanic(),
                content.difficulty(),
                content.impactLevel(),
                content.measurementType(),
                primaryMuscles,
                equipmentNames,
                FileStorage.urlOf(content.imagePath()),
                content.videoSource() != null,
                // Bài yêu thích làm ở T3-04.
                false);
    }
}

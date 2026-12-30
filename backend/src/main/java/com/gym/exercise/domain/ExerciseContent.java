package com.gym.exercise.domain;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.exercise.MeasurementType;
import com.gym.exercise.Mechanic;
import java.util.Set;

/**
 * Phần nội dung người đăng nhập vào, đã chuẩn hóa.
 *
 * @param mechanic có thể {@code null} với bài không phải {@code STRENGTH}
 * @param imagePath đường dẫn trong kho tệp
 * @param videoUrl đường dẫn trong kho tệp khi {@code UPLOAD}, liên kết khi {@code YOUTUBE}
 */
public record ExerciseContent(
        String name,
        String nameVi,
        String instructions,
        ExerciseCategory category,
        Mechanic mechanic,
        Level difficulty,
        ImpactLevel impactLevel,
        MeasurementType measurementType,
        boolean perSide,
        Set<Long> primaryMuscleIds,
        Set<Long> secondaryMuscleIds,
        Set<BodyRegion> contraindications,
        Set<Long> equipmentIds,
        String imagePath,
        VideoSource videoSource,
        String videoUrl) {
}

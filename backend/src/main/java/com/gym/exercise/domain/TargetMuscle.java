package com.gym.exercise.domain;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** Một nhóm cơ của bài, là cơ chính hoặc cơ phụ. */
@Embeddable
public record TargetMuscle(Long muscleGroupId, @Enumerated(EnumType.STRING) MuscleRole role) {
}

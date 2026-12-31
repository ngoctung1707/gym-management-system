package com.gym.plan.application;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.Level;
import com.gym.exercise.MuscleGroupInfo;
import com.gym.plan.domain.PlanImpact;
import java.time.Instant;
import java.util.List;

/** Schema {@code TrainingProfile}. */
public record TrainingProfileView(
        GoalRef goal,
        Level level,
        List<Integer> availableDays,
        int maxSessionMinutes,
        List<BodyRegion> injuredRegions,
        List<MuscleGroupInfo> focusMuscleGroups,
        String note,
        Instant updatedAt,
        PlanImpact planImpact) {

    /** Không in chấn thương và ghi chú. */
    @Override
    public String toString() {
        return "TrainingProfileView[]";
    }
}

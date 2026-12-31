package com.gym.plan.application;

import com.gym.plan.domain.TrainingGoal;

/** Schema {@code GoalRef}. */
public record GoalRef(long id, String code, String name) {

    static GoalRef of(TrainingGoal goal) {
        return new GoalRef(goal.id(), goal.code(), goal.name());
    }
}

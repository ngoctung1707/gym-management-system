package com.gym.plan.application;

/** Schema {@code TrainingGoalOption}. */
public record TrainingGoalView(
        long id,
        String code,
        String name,
        String description,
        boolean requiresTrainer,
        boolean selectable,
        boolean suggested,
        String suggestReason) {

    /** Không in lý do: nó nói về thể trạng. */
    @Override
    public String toString() {
        return "TrainingGoalView[code=" + code + "]";
    }
}

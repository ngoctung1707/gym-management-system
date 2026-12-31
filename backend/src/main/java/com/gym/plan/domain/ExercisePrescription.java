package com.gym.plan.domain;

import com.gym.exercise.Level;
import com.gym.exercise.MeasurementType;
import java.util.Map;

/** Số hiệp, số lần, thời gian nghỉ khi hệ thống tự soạn (05 mục 7.5). Java thuần. */
final class ExercisePrescription {

    private static final Map<String, GoalTable> TABLES = Map.of(
            "STRENGTH", new GoalTable(new Reps(4, 4, 6, 180), new Reps(3, 8, 10, 90)),
            "MUSCLE_GAIN", new GoalTable(new Reps(4, 6, 10, 120), new Reps(3, 10, 12, 75)),
            "RECOMPOSITION", new GoalTable(new Reps(3, 8, 10, 90), new Reps(3, 10, 12, 60)),
            "FAT_LOSS", new GoalTable(new Reps(3, 8, 12, 75), new Reps(3, 12, 15, 60)),
            "MAINTENANCE", new GoalTable(new Reps(3, 8, 12, 75), new Reps(2, 10, 15, 60)),
            "ENDURANCE", new GoalTable(new Reps(3, 12, 15, 45), new Reps(2, 15, 20, 45)),
            "MOBILITY", new GoalTable(new Reps(2, 8, 10, 30), new Reps(2, 8, 10, 30)));

    private final GoalTable table;
    private final Level level;
    private final int cardioSeconds;

    /** @throws IllegalArgumentException mục tiêu không có trong bảng, như Thi đấu do PT soạn */
    ExercisePrescription(String goal, Level level, int maxSessionMinutes) {
        this.table = TABLES.get(goal);
        if (table == null) {
            throw new IllegalArgumentException("Hệ thống không tự soạn kế hoạch cho mục tiêu " + goal);
        }
        this.level = level;
        this.cardioSeconds = cardioSeconds(maxSessionMinutes);
    }

    SelectedExercise prescribe(ExerciseFacts exercise) {
        if (exercise.measurementType() == MeasurementType.DURATION) {
            return switch (exercise.category()) {
                case CARDIO -> timed(exercise, 1, cardioSeconds, 60);
                case RECOVERY -> timed(exercise, 2, 30, 15);
                case STRENGTH, HYBRID -> timed(exercise, 3, holdSeconds(), 45);
            };
        }
        Reps reps = exercise.isCompound() ? table.compound() : table.isolation();
        int sets = level == Level.BEGINNER ? Math.max(2, reps.sets() - 1) : reps.sets();
        return new SelectedExercise(exercise.id(), sets, reps.min(), reps.max(), null, reps.restSeconds());
    }

    private int holdSeconds() {
        return switch (level) {
            case BEGINNER -> 20;
            case INTERMEDIATE -> 40;
            case ADVANCED -> 60;
        };
    }

    /** Chia đều cho 3 bài, bội số của một phút, trong khoảng 5–15 phút. */
    private static int cardioSeconds(int maxSessionMinutes) {
        int perExercise = (maxSessionMinutes * 60 - SessionDurationEstimator.WARM_UP_SECONDS)
                / PlanValidator.MIN_EXERCISES;
        return Math.clamp((perExercise - 120) / 60 * 60, 300, 900);
    }

    private static SelectedExercise timed(ExerciseFacts exercise, int sets, int seconds, int restSeconds) {
        return new SelectedExercise(exercise.id(), sets, null, null, seconds, restSeconds);
    }

    private record GoalTable(Reps compound, Reps isolation) {
    }

    private record Reps(int sets, int min, int max, int restSeconds) {
    }
}

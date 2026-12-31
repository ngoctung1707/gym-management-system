package com.gym.plan.domain;

import java.util.List;
import java.util.Map;

/** Ước lượng thời lượng buổi tập (05 mục 7.2; BR-41). Java thuần. */
public final class SessionDurationEstimator {

    static final int WARM_UP_SECONDS = 300;
    private static final int CHANGE_EXERCISE_SECONDS = 60;
    private static final int SECONDS_PER_REP = 4;

    private SessionDurationEstimator() {
    }

    /** @param exercises phải có đủ mọi bài trong {@code items} */
    public static int estimateMinutes(List<SelectedExercise> items, Map<Long, ExerciseFacts> exercises) {
        return toMinutes(WARM_UP_SECONDS + items.stream()
                .mapToInt(item -> seconds(item, exercises.get(item.exerciseId()))).sum());
    }

    static int seconds(SelectedExercise item, ExerciseFacts exercise) {
        int work = item.durationSeconds() != null ? item.durationSeconds() : SECONDS_PER_REP * item.repMax();
        int workBothSides = exercise.perSide() ? work * 2 : work;
        return CHANGE_EXERCISE_SECONDS + item.sets() * (workBothSides + item.restSeconds());
    }

    /** Làm tròn nửa lên: giới hạn được so với đúng số phút người dùng nhìn thấy. */
    static int toMinutes(int seconds) {
        return (seconds + 30) / 60;
    }
}

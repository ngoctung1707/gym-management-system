package com.gym.plan.domain;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.Level;
import java.util.Set;

/**
 * Phần hội viên khai trong hồ sơ tập, đã kiểm tra và chuẩn hóa.
 *
 * @param availableDays 1 = thứ Hai … 7 = Chủ nhật
 * @param note {@code null} khi để trống
 */
public record TrainingPreferences(
        long goalId,
        Level level,
        Set<Integer> availableDays,
        int maxSessionMinutes,
        Set<BodyRegion> injuredRegions,
        Set<Long> focusMuscleGroupIds,
        String note) {

    public TrainingPreferences {
        availableDays = Set.copyOf(availableDays);
        injuredRegions = Set.copyOf(injuredRegions);
        focusMuscleGroupIds = Set.copyOf(focusMuscleGroupIds);
    }

    /** Không in chấn thương và ghi chú: đây là dữ liệu sức khỏe. */
    @Override
    public String toString() {
        return "TrainingPreferences[goalId=" + goalId + "]";
    }
}

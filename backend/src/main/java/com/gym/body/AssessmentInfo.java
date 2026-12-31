package com.gym.body;

import com.gym.exercise.ImpactLevel;
import java.time.Instant;
import java.util.Map;

/**
 * Một lần đánh giá thể trạng cho module khác đọc, không kèm số liệu sức khỏe.
 *
 * @param measuredAt lần đo mới nhất mà đánh giá đã dùng
 * @param stale lần đo đó đã quá hạn dùng, nên đo lại
 * @param suggestedGoals mã mục tiêu gợi ý (BR-32) và lý do để hiện cho hội viên
 */
public record AssessmentInfo(
        long id, ImpactLevel maxImpactLevel, Instant measuredAt, boolean stale, Map<String, String> suggestedGoals) {

    public AssessmentInfo {
        suggestedGoals = Map.copyOf(suggestedGoals);
    }
}

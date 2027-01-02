package com.gym.body;

import com.gym.body.GoalCatalog.Goal;
import com.gym.exercise.ImpactLevel;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Schema {@code BodyAssessment}: đánh giá để hiển thị cho hội viên và cho PT đang phụ trách.
 *
 * @param suggestMeasure tính theo ngày xem; các phần còn lại giữ như lúc đánh giá
 */
public record BodyAssessmentDetails(
        long id,
        Instant assessedAt,
        BigDecimal bmi,
        ImpactLevel maxImpactLevel,
        List<Finding> findings,
        List<Goal> suggestedGoals,
        boolean suggestMeasure,
        String disclaimer) {

    /** Người dùng đã duyệt câu này (NFR-04). */
    public static final String DISCLAIMER = "Đánh giá này được tính tự động từ số liệu đã nhập, chỉ để tham khảo khi "
            + "chọn bài tập. Đây không phải chẩn đoán y tế và không thay thế tư vấn của bác sĩ hay huấn luyện viên. Hãy "
            + "dừng tập và nghỉ ngơi nếu thấy đau, chóng mặt hoặc khó thở.";

    /** Không in số liệu sức khỏe. */
    @Override
    public String toString() {
        return "BodyAssessmentDetails[id=" + id + "]";
    }

    /** @param effect ảnh hưởng tới kế hoạch tập */
    public record Finding(
            FindingType type,
            BigDecimal measuredValue,
            BigDecimal thresholdValue,
            FindingBasis basis,
            Instant measuredAt,
            String effect) {

        /** Không in số liệu sức khỏe. */
        @Override
        public String toString() {
            return "Finding[type=" + type + "]";
        }
    }
}

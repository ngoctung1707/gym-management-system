package com.gym.body.api;

import com.gym.body.GoalCatalog.Goal;
import com.gym.body.application.BodyAssessmentView;
import com.gym.body.domain.BodyAssessmentFinding;
import com.gym.body.domain.FindingBasis;
import com.gym.body.domain.FindingType;
import com.gym.exercise.ImpactLevel;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

record BodyAssessmentResponse(
        long id,
        Instant assessedAt,
        BigDecimal bmi,
        ImpactLevel maxImpactLevel,
        List<Finding> findings,
        List<Goal> suggestedGoals,
        boolean suggestMeasure,
        String disclaimer) {

    /** Người dùng đã duyệt câu này (NFR-04). */
    static final String DISCLAIMER = "Đánh giá này được tính tự động từ số liệu đã nhập, chỉ để tham khảo khi chọn bài "
            + "tập. Đây không phải chẩn đoán y tế và không thay thế tư vấn của bác sĩ hay huấn luyện viên. Hãy dừng tập "
            + "và nghỉ ngơi nếu thấy đau, chóng mặt hoặc khó thở.";

    static BodyAssessmentResponse of(BodyAssessmentView view) {
        return new BodyAssessmentResponse(
                view.id(),
                view.assessedAt(),
                PlainNumber.of(view.bmi()),
                view.maxImpactLevel(),
                view.findings().stream().map(finding -> Finding.of(finding, view.maxImpactLevel())).toList(),
                view.suggestedGoals(),
                view.suggestMeasure(),
                DISCLAIMER);
    }

    /** Không in số liệu sức khỏe. */
    @Override
    public String toString() {
        return "BodyAssessmentResponse[id=" + id + "]";
    }

    record Finding(
            FindingType type,
            BigDecimal measuredValue,
            BigDecimal thresholdValue,
            FindingBasis basis,
            Instant measuredAt,
            String effect) {

        static Finding of(BodyAssessmentFinding finding, ImpactLevel maxImpactLevel) {
            return new Finding(
                    finding.type(),
                    PlainNumber.of(finding.measuredValue()),
                    PlainNumber.of(finding.thresholdValue()),
                    finding.basis(),
                    finding.measuredAt(),
                    effectOf(finding.type(), maxImpactLevel));
        }

        /** Không in số liệu sức khỏe. */
        @Override
        public String toString() {
            return "Finding[type=" + type + "]";
        }

        private static String effectOf(FindingType type, ImpactLevel maxImpactLevel) {
            return switch (type) {
                case HIGH_BMI -> "Kế hoạch tập chỉ dùng bài va đập thấp";
                // % mỡ cao mà BMI dưới ngưỡng vừa thì không hạ mức va đập.
                case HIGH_BODY_FAT -> maxImpactLevel == ImpactLevel.HIGH
                        ? "Không hạn chế bài tập"
                        : "Kế hoạch tập không dùng bài va đập cao";
                case HIGH_VISCERAL_FAT, LOW_MUSCLE_MASS -> "Không hạn chế bài tập";
            };
        }
    }
}

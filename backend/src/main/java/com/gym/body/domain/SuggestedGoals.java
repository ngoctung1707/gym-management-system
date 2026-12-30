package com.gym.body.domain;

import com.gym.exercise.ImpactLevel;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Mục tiêu gợi ý (BR-32), suy ra được từ phần đã lưu của một đánh giá nên không cần lưu riêng. */
public final class SuggestedGoals {

    private static final String FAT_LOSS = "FAT_LOSS";
    private static final String RECOMPOSITION = "RECOMPOSITION";

    private SuggestedGoals() {
    }

    /** Mã mục tiêu, theo thứ tự chữ cái. */
    public static Set<String> of(ImpactLevel maxImpactLevel, List<BodyAssessmentFinding> findings) {
        Set<String> goals = new TreeSet<>();
        for (BodyAssessmentFinding finding : findings) {
            switch (finding.type()) {
                case HIGH_BMI -> goals.add(FAT_LOSS);
                case HIGH_BODY_FAT -> {
                    goals.add(RECOMPOSITION);
                    // BMI từ ngưỡng vừa trở lên thì mức va đập đã bị hạ. Không hạ nghĩa là nhẹ cân: không gợi ý giảm mỡ.
                    if (maxImpactLevel != ImpactLevel.HIGH) {
                        goals.add(FAT_LOSS);
                    }
                }
                case HIGH_VISCERAL_FAT -> goals.addAll(List.of(FAT_LOSS, "ENDURANCE"));
                case LOW_MUSCLE_MASS -> goals.addAll(List.of("MUSCLE_GAIN", RECOMPOSITION));
            }
        }
        return goals;
    }
}

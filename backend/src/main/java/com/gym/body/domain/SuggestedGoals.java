package com.gym.body.domain;

import com.gym.body.FindingType;
import com.gym.exercise.ImpactLevel;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Mục tiêu gợi ý (BR-32), suy ra được từ phần đã lưu của một đánh giá nên không cần lưu riêng. */
public final class SuggestedGoals {

    private static final String FAT_LOSS = "FAT_LOSS";
    private static final String RECOMPOSITION = "RECOMPOSITION";

    private SuggestedGoals() {
    }

    /** Mã mục tiêu, theo thứ tự chữ cái. */
    public static Set<String> of(ImpactLevel maxImpactLevel, List<BodyAssessmentFinding> findings) {
        return withReasons(maxImpactLevel, findings).keySet();
    }

    /** Mã mục tiêu theo thứ tự chữ cái, kèm những phát hiện dẫn tới gợi ý đó. */
    public static Map<String, Set<FindingType>> withReasons(
            ImpactLevel maxImpactLevel, List<BodyAssessmentFinding> findings) {
        Map<String, Set<FindingType>> goals = new TreeMap<>();
        for (BodyAssessmentFinding finding : findings) {
            for (String goal : goalsOf(finding.type(), maxImpactLevel)) {
                goals.computeIfAbsent(goal, code -> new TreeSet<>()).add(finding.type());
            }
        }
        return goals;
    }

    private static List<String> goalsOf(FindingType type, ImpactLevel maxImpactLevel) {
        return switch (type) {
            case HIGH_BMI -> List.of(FAT_LOSS);
            // BMI từ ngưỡng vừa trở lên thì mức va đập đã bị hạ. Không hạ nghĩa là nhẹ cân: không gợi ý giảm mỡ.
            case HIGH_BODY_FAT -> maxImpactLevel == ImpactLevel.HIGH
                    ? List.of(RECOMPOSITION) : List.of(RECOMPOSITION, FAT_LOSS);
            case HIGH_VISCERAL_FAT -> List.of(FAT_LOSS, "ENDURANCE");
            case LOW_MUSCLE_MASS -> List.of("MUSCLE_GAIN", RECOMPOSITION);
        };
    }
}

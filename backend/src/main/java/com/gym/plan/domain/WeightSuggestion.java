package com.gym.plan.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/** Gợi ý mức tạ cho lần tập sau (05 mục 8; FR-PLAN-10). Java thuần. */
public final class WeightSuggestion {

    private static final BigDecimal INCREASE = new BigDecimal("1.02");
    private static final BigDecimal STEP_KG = new BigDecimal("2.5");

    private WeightSuggestion() {
    }

    /**
     * Chỉ xét các hiệp ở mức tạ cao nhất: mọi hiệp đạt {@code repMax} và ít nhất một hiệp vượt.
     *
     * @param lastSets các hiệp của lần gần nhất có tập bài này
     * @return rỗng khi giữ mức cũ, hoặc khi có hiệp không ghi mức tạ
     */
    public static Optional<BigDecimal> suggest(List<PerformedSet> lastSets, int repMax) {
        if (lastSets.stream().anyMatch(set -> set.weightKg() == null || set.weightKg().signum() <= 0)) {
            return Optional.empty();
        }
        return lastSets.stream().map(PerformedSet::weightKg).max(BigDecimal::compareTo)
                .filter(top -> {
                    List<Integer> reps = lastSets.stream()
                            .filter(set -> set.weightKg().compareTo(top) == 0).map(PerformedSet::reps).toList();
                    return reps.stream().allMatch(count -> count >= repMax)
                            && reps.stream().anyMatch(count -> count > repMax);
                })
                .map(top -> top.multiply(INCREASE).divide(STEP_KG, 0, RoundingMode.CEILING).multiply(STEP_KG));
    }

    /** @param weightKg {@code null} với hiệp không dùng tạ */
    public record PerformedSet(BigDecimal weightKg, int reps) {
    }
}

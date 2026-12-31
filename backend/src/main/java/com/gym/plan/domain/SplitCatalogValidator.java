package com.gym.plan.domain;

import com.gym.exercise.Level;
import com.gym.plan.domain.CatalogViolation.Code;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

/** Kiểm tra danh mục mục tiêu và kiểu lịch trước khi lưu (05 mục 3; BR-26). Java thuần. */
public final class SplitCatalogValidator {

    private SplitCatalogValidator() {
    }

    /** @return rỗng khi danh mục hợp lệ */
    public static List<CatalogViolation> validate(SplitCatalog catalog) {
        List<CatalogViolation> violations = new ArrayList<>();
        for (SplitCatalog.Goal goal : catalog.goals()) {
            if (!goal.requiresTrainer()
                    && catalog.splitsOf(goal).stream().noneMatch(SplitCatalogValidator::isFallback)) {
                violations.add(new CatalogViolation(Code.GOAL_WITHOUT_FALLBACK_SPLIT, goal.code(), null));
            }
            if (new HashSet<>(goal.splitPriorities().values()).size() != goal.splitPriorities().size()) {
                violations.add(new CatalogViolation(Code.DUPLICATE_PRIORITY, goal.code(), null));
            }
        }
        for (SplitCatalog.Split split : catalog.splits()) {
            split.sessionCounts().stream().sorted()
                    .filter(count -> count >= 2 && hasMixedAdjacency(split.sequence(count)))
                    .forEach(count -> violations.add(
                            new CatalogViolation(Code.MIXED_ADJACENCY, split.code(), count)));
        }
        return violations;
    }

    private static boolean isFallback(SplitCatalog.Split split) {
        return split.sessionCounts().contains(1)
                && split.minLevel() == Level.BEGINNER && split.maxLevel() == Level.ADVANCED;
    }

    private static boolean hasMixedAdjacency(List<SplitCatalog.Template> sequence) {
        return IntStream.range(0, sequence.size())
                .mapToObj(i -> Collections.disjoint(
                        sequence.get(i).muscles(), sequence.get((i + 1) % sequence.size()).muscles()))
                .distinct().count() > 1;
    }
}

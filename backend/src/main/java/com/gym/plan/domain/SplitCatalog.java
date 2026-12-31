package com.gym.plan.domain;

import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.Level;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/** Danh mục mục tiêu và kiểu lịch, chỉ gồm mục đang dùng. */
public record SplitCatalog(List<Goal> goals, List<Split> splits) {

    public SplitCatalog {
        goals = List.copyOf(goals);
        splits = List.copyOf(splits);
    }

    public Goal goal(String code) {
        return goals.stream().filter(goal -> goal.code().equals(code)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không có mục tiêu " + code));
    }

    public Split split(String code) {
        return splits.stream().filter(split -> split.code().equals(code)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không có kiểu lịch " + code));
    }

    /** Kiểu lịch của mục tiêu, bỏ kiểu không còn trong danh mục. */
    List<Split> splitsOf(Goal goal) {
        return splits.stream().filter(split -> goal.splitPriorities().containsKey(split.code())).toList();
    }

    /** @param splitPriorities mã kiểu lịch → thứ tự ưu tiên, 1 là ưu tiên nhất */
    public record Goal(String code, boolean requiresTrainer, Map<String, Integer> splitPriorities) {

        public Goal {
            splitPriorities = Map.copyOf(splitPriorities);
        }
    }

    /** @param templates buổi mẫu theo {@code cycleOrder} */
    public record Split(
            String code, Set<Integer> sessionCounts, Level minLevel, Level maxLevel, List<Template> templates) {

        public Split {
            sessionCounts = Set.copyOf(sessionCounts);
            templates = List.copyOf(templates);
        }

        public boolean fits(Level level) {
            return minLevel.compareTo(level) <= 0 && level.compareTo(maxLevel) <= 0;
        }

        /** {@code count} buổi, lấy vòng theo {@code cycleOrder}. */
        public List<Template> sequence(int count) {
            return IntStream.range(0, count).mapToObj(i -> templates.get(i % templates.size())).toList();
        }
    }

    /** @param muscles mã nhóm cơ của buổi */
    public record Template(String code, ExerciseCategory category, Set<String> muscles) {

        public Template {
            muscles = Set.copyOf(muscles);
        }
    }
}

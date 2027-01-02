package com.gym.plan.domain;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.Level;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * So hồ sơ tập với một kế hoạch (BR-25). Dùng cho kế hoạch đang chạy khi hội viên sửa hồ sơ, và cho bản nháp trước khi áp
 * dụng. Java thuần.
 */
public final class PlanImpactCalculator {

    private PlanImpactCalculator() {
    }

    /** @param options kiểu lịch hợp với hồ sơ mới, đã xét BR-56; chỉ gọi khi ngày rảnh khác */
    public static Change compare(CurrentPlan plan, Wishes wishes, Supplier<SplitOptions> options) {
        if (!plan.goal().equals(wishes.goal())
                || plan.level() != wishes.level()
                || isTooLong(plan, wishes)
                || !Collections.disjoint(plan.contraindications(), wishes.injuredRegions())) {
            return Change.of(PlanImpact.NEW_PLAN_NEEDED);
        }
        if (plan.availableDays().equals(wishes.availableDays())) {
            return Change.of(PlanImpact.NONE);
        }
        SplitOptions possible = options.get();
        Optional<List<Integer>> days = possible.options().stream()
                .filter(option -> option.split().code().equals(plan.split()))
                .map(option -> option.sessions().stream().map(PlacedSession::dayOfWeek).toList())
                .findFirst();
        if (days.isEmpty() || days.get().size() != plan.days().size()) {
            return Change.of(PlanImpact.NEW_PLAN_NEEDED);
        }
        // Ngày do PT xếp thì giữ, miễn là vẫn còn rảnh
        if (plan.reviewed() && wishes.availableDays().containsAll(plan.days())) {
            return Change.of(PlanImpact.NONE);
        }
        return days.get().equals(plan.days())
                ? Change.of(PlanImpact.NONE)
                : new Change(PlanImpact.DAYS_CHANGED_NEXT_WEEK, days.get());
    }

    /** PT được cố ý xếp buổi dài hơn, nên kế hoạch PT đã duyệt chỉ bị tính khi hội viên giảm thời lượng. */
    private static boolean isTooLong(CurrentPlan plan, Wishes wishes) {
        return plan.longestSessionMinutes() > wishes.maxSessionMinutes()
                && !(plan.reviewed() && wishes.maxSessionMinutes() >= plan.maxSessionMinutes());
    }

    /**
     * @param split mã kiểu lịch
     * @param days ngày tập theo thứ tự buổi, 1 = thứ Hai … 7 = Chủ nhật
     * @param availableDays ảnh chụp ngày rảnh lúc soạn
     * @param maxSessionMinutes ảnh chụp thời lượng lúc soạn hoặc lúc PT duyệt
     * @param contraindications vùng chống chỉ định của mọi bài, trừ những vùng PT đã biết khi cố ý giữ bài
     * @param reviewed PT đã duyệt
     */
    public record CurrentPlan(
            String goal,
            Level level,
            String split,
            List<Integer> days,
            Set<Integer> availableDays,
            int longestSessionMinutes,
            int maxSessionMinutes,
            Set<BodyRegion> contraindications,
            boolean reviewed) {
    }

    /** Phần của hồ sơ tập quyết định kế hoạch có còn hợp không. Đổi riêng nhóm cơ cần cải thiện thì vẫn hợp. */
    public record Wishes(
            String goal,
            Level level,
            Set<Integer> availableDays,
            int maxSessionMinutes,
            Set<BodyRegion> injuredRegions) {
    }

    /** @param days dãy ngày tập mới, chỉ có với {@link PlanImpact#DAYS_CHANGED_NEXT_WEEK} */
    public record Change(PlanImpact impact, List<Integer> days) {

        static Change of(PlanImpact impact) {
            return new Change(impact, null);
        }
    }
}

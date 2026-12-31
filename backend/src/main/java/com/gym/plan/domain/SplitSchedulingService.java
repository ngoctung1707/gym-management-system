package com.gym.plan.domain;

import com.gym.exercise.Level;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

/** Chọn kiểu lịch và xếp ngày (05 mục 3; BR-08, BR-21 → 25). Java thuần. */
public final class SplitSchedulingService {

    private static final int DAYS_PER_WEEK = 7;

    private final SplitCatalog catalog;
    private final Map<Level, Integer> maxSessions;

    /** @param maxSessions số buổi tối đa mỗi tuần theo trình độ */
    public SplitSchedulingService(SplitCatalog catalog, Map<Level, Integer> maxSessions) {
        this.catalog = catalog;
        this.maxSessions = Map.copyOf(maxSessions);
    }

    /**
     * Các kiểu lịch xếp được nhiều buổi nhất, theo thứ tự ưu tiên.
     *
     * @param availableDays 1 = thứ Hai … 7 = Chủ nhật
     * @param cap giới hạn thêm khi đề xuất lịch nhẹ hơn (BR-08), {@code null} nếu không có
     * @throws IllegalStateException danh mục không xếp được lịch nào, tức đã vi phạm BR-26(1)
     */
    public SplitOptions determineSplitOptions(
            String goalCode, Level level, Set<Integer> availableDays, Integer cap) {
        SplitCatalog.Goal goal = catalog.goal(goalCode);
        if (goal.requiresTrainer()) {
            return new SplitOptions(true, null, List.of());
        }
        int limit = Math.min(availableDays.size(), maxSessions.get(level));
        int most = cap == null ? limit : Math.min(limit, cap);

        List<SplitCatalog.Split> splits = catalog.splitsOf(goal).stream()
                .filter(split -> split.fits(level))
                .sorted(Comparator.comparing(split -> goal.splitPriorities().get(split.code())))
                .toList();
        List<SplitOption> best = new ArrayList<>();
        int bestCount = 0;
        for (SplitCatalog.Split split : splits) {
            List<PlacedSession> sessions = arrangeMost(split, most, availableDays);
            if (sessions.size() > bestCount) {
                best.clear();
                bestCount = sessions.size();
            }
            if (!sessions.isEmpty() && sessions.size() == bestCount) {
                best.add(new SplitOption(split, best.isEmpty(), sessions));
            }
        }
        if (best.isEmpty()) {
            throw new IllegalStateException("Danh mục kiểu lịch không xếp được lịch cho mục tiêu " + goalCode);
        }
        return new SplitOptions(false, bestCount, best);
    }

    private List<PlacedSession> arrangeMost(SplitCatalog.Split split, int most, Set<Integer> availableDays) {
        return split.sessionCounts().stream()
                .filter(count -> count <= most)
                .sorted(Comparator.reverseOrder())
                .flatMap(count -> arrangeSessions(split, count, availableDays).stream())
                .findFirst()
                .orElse(List.of());
    }

    /**
     * Xếp {@code count} buổi sao cho khoảng cách lớn nhất giữa hai ngày tập là nhỏ nhất; bằng nhau thì lấy dãy ngày nhỏ
     * hơn. Rỗng khi cách nào cũng có hai buổi chung nhóm cơ ở hai ngày liền kề (BR-22), tính cả Chủ nhật sang thứ Hai.
     */
    public Optional<List<PlacedSession>> arrangeSessions(
            SplitCatalog.Split split, int count, Set<Integer> availableDays) {
        List<SplitCatalog.Template> sequence = split.sequence(count);
        List<Integer> best = null;
        int bestGap = Integer.MAX_VALUE;
        for (List<Integer> days : combinations(List.copyOf(new TreeSet<>(availableDays)), count)) {
            int widest = widestGap(days);
            if (widest < bestGap && keepsRecovery(sequence, days)) {
                best = days;
                bestGap = widest;
            }
        }
        if (best == null) {
            return Optional.empty();
        }
        List<Integer> days = best;
        return Optional.of(IntStream.range(0, count)
                .mapToObj(i -> new PlacedSession(days.get(i), sequence.get(i)))
                .toList());
    }

    private static boolean keepsRecovery(List<SplitCatalog.Template> sequence, List<Integer> days) {
        for (int i = 0; i < days.size(); i++) {
            int next = (i + 1) % days.size();
            if (gap(days, i) == 1
                    && !Collections.disjoint(sequence.get(i).muscles(), sequence.get(next).muscles())) {
                return false;
            }
        }
        return true;
    }

    private static int widestGap(List<Integer> days) {
        return IntStream.range(0, days.size()).map(i -> gap(days, i)).max().orElseThrow();
    }

    /** Số ngày tới buổi kế theo vòng tuần; một buổi mỗi tuần thì cách chính nó 7 ngày. */
    private static int gap(List<Integer> days, int i) {
        int gap = Math.floorMod(days.get((i + 1) % days.size()) - days.get(i), DAYS_PER_WEEK);
        return gap == 0 ? DAYS_PER_WEEK : gap;
    }

    /** Mọi tổ hợp {@code size} ngày, theo thứ tự từ điển. */
    private static List<List<Integer>> combinations(List<Integer> days, int size) {
        if (size == 0) {
            return List.of(List.of());
        }
        List<List<Integer>> result = new ArrayList<>();
        for (int i = 0; i <= days.size() - size; i++) {
            for (List<Integer> rest : combinations(days.subList(i + 1, days.size()), size - 1)) {
                List<Integer> combination = new ArrayList<>(List.of(days.get(i)));
                combination.addAll(rest);
                result.add(combination);
            }
        }
        return result;
    }
}

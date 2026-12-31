package com.gym.plan.domain;

import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/** Đổi các thứ trong tuần ra cột mảng của CSDL, luôn theo thứ tự tăng dần. */
final class Days {

    private Days() {
    }

    static Integer[] toColumn(Collection<Integer> days) {
        return days.stream().sorted().toArray(Integer[]::new);
    }

    static Set<Integer> fromColumn(Integer[] days) {
        return Arrays.stream(days).collect(Collectors.toUnmodifiableSet());
    }
}

package com.gym.plan.application;

import com.gym.plan.application.Planning.SplitText;
import com.gym.plan.domain.PlacedSession;
import com.gym.plan.domain.SplitOption;
import com.gym.plan.domain.SplitOptions;
import java.util.List;

/** Schema {@code SplitOptions}. */
public record SplitOptionsView(boolean requiresTrainer, Integer sessionCount, List<Option> options) {

    static SplitOptionsView of(Planning planning) {
        SplitOptions found = planning.options();
        return new SplitOptionsView(found.requiresTrainer(), found.sessionCount(),
                found.options().stream().map(option -> Option.of(option, planning)).toList());
    }

    /** @param extraRestDays ngày rảnh nhưng kiểu lịch này để nghỉ */
    public record Option(
            long splitId,
            String code,
            String name,
            String description,
            boolean recommended,
            List<Session> sessions,
            List<Integer> extraRestDays) {

        private static Option of(SplitOption option, Planning planning) {
            SplitText split = planning.splits().get(option.split().code());
            List<Integer> trainingDays = option.sessions().stream().map(PlacedSession::dayOfWeek).toList();
            return new Option(
                    split.id(),
                    option.split().code(),
                    split.name(),
                    split.description(),
                    option.recommended(),
                    option.sessions().stream()
                            .map(session -> new Session(
                                    session.dayOfWeek(), split.sessionNames().get(session.template().code())))
                            .toList(),
                    planning.preferences().availableDays().stream()
                            .filter(day -> !trainingDays.contains(day)).sorted().toList());
        }
    }

    public record Session(int dayOfWeek, String name) {
    }
}

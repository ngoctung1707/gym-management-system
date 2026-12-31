package com.gym.plan.application;

import com.gym.appointment.TrainingAvailability;
import com.gym.body.GoalCatalog;
import com.gym.plan.domain.TrainingGoal;
import com.gym.plan.domain.TrainingGoalRepository;
import com.gym.plan.domain.TrainingPreferences;
import com.gym.plan.domain.TrainingProfile;
import com.gym.plan.domain.TrainingProfileRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Danh mục mục tiêu cho {@code body}, mục tiêu và ngày rảnh đã khai cho {@code appointment}. */
@Component
class DeclaredPreferences implements GoalCatalog, TrainingAvailability {

    private final TrainingGoalRepository goals;
    private final TrainingProfileRepository profiles;

    DeclaredPreferences(TrainingGoalRepository goals, TrainingProfileRepository profiles) {
        this.goals = goals;
        this.profiles = profiles;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Goal> findActive(Collection<String> codes) {
        return codes.isEmpty() ? List.of() : goals.findByActiveTrueOrderBySortOrderAscIdAsc().stream()
                .filter(goal -> codes.contains(goal.code()))
                .map(goal -> new Goal(goal.id(), goal.code(), goal.name()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Preference> find(Collection<Long> memberIds) {
        if (memberIds.isEmpty()) {
            return Map.of();
        }
        List<TrainingProfile> found = profiles.findByMemberIdIn(memberIds);
        Map<Long, TrainingGoal> byId = goals
                .findByIdIn(found.stream().map(profile -> profile.preferences().goalId()).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(TrainingGoal::id, Function.identity()));
        return found.stream().collect(Collectors.toMap(TrainingProfile::memberId, profile -> {
            TrainingPreferences preferences = profile.preferences();
            return new Preference(byId.get(preferences.goalId()).name(), preferences.availableDays());
        }));
    }
}

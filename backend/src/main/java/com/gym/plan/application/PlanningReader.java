package com.gym.plan.application;

import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.exercise.ExerciseApi;
import com.gym.exercise.ExerciseInfo;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.exercise.MuscleGroupInfo;
import com.gym.plan.application.Planning.SplitText;
import com.gym.plan.domain.CandidateFilter;
import com.gym.plan.domain.ExerciseFacts;
import com.gym.plan.domain.SplitCatalog;
import com.gym.plan.domain.SplitSessionTemplate;
import com.gym.plan.domain.TrainingGoal;
import com.gym.plan.domain.TrainingGoalRepository;
import com.gym.plan.domain.TrainingPreferences;
import com.gym.plan.domain.WorkoutSplit;
import com.gym.plan.domain.WorkoutSplitRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Đọc danh mục, bài tập và tham số để soạn kế hoạch. */
@Component
class PlanningReader {

    private final TrainingGoalRepository goals;
    private final WorkoutSplitRepository splits;
    private final ExerciseApi exercises;
    private final SettingService settings;

    PlanningReader(
            TrainingGoalRepository goals,
            WorkoutSplitRepository splits,
            ExerciseApi exercises,
            SettingService settings) {
        this.goals = goals;
        this.splits = splits;
        this.exercises = exercises;
        this.settings = settings;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Planning read(TrainingPreferences preferences, ImpactLevel maxImpactLevel) {
        List<TrainingGoal> activeGoals = goals.findByActiveTrueOrderBySortOrderAscIdAsc();
        List<WorkoutSplit> activeSplits = splits.findByActiveTrueOrderById();
        List<MuscleGroupInfo> muscles = exercises.muscleGroups();
        List<ExerciseInfo> published = exercises.findPublished();
        return new Planning(
                preferences,
                activeGoals.stream().filter(goal -> goal.id() == preferences.goalId())
                        .map(TrainingGoal::code).findFirst().orElse(null),
                codes(muscles, preferences.focusMuscleGroupIds()),
                catalogOf(activeGoals, activeSplits, muscles),
                Map.of(Level.BEGINNER, settings.getInt(SettingKey.PLAN_MAX_SESSIONS_BEGINNER),
                        Level.INTERMEDIATE, settings.getInt(SettingKey.PLAN_MAX_SESSIONS_INTERMEDIATE),
                        Level.ADVANCED, settings.getInt(SettingKey.PLAN_MAX_SESSIONS_ADVANCED)),
                activeSplits.stream().collect(Collectors.toMap(WorkoutSplit::code, PlanningReader::textOf)),
                new CandidateFilter(preferences.injuredRegions(), maxImpactLevel),
                published.stream().map(PlanningReader::factsOf)
                        .collect(Collectors.toMap(ExerciseFacts::id, Function.identity())),
                published.stream().collect(Collectors.toMap(ExerciseInfo::id, info -> info.summary().name())));
    }

    static ExerciseFacts factsOf(ExerciseInfo info) {
        return new ExerciseFacts(
                info.id(),
                info.summary().category(),
                info.summary().mechanic(),
                info.summary().difficulty(),
                info.summary().impactLevel(),
                info.summary().measurementType(),
                info.perSide(),
                codes(info.summary().primaryMuscles()),
                codes(info.secondaryMuscles()),
                info.contraindications(),
                info.available());
    }

    private static SplitCatalog catalogOf(
            List<TrainingGoal> goals, List<WorkoutSplit> splits, List<MuscleGroupInfo> muscles) {
        Map<Long, String> splitCodes =
                splits.stream().collect(Collectors.toMap(WorkoutSplit::id, WorkoutSplit::code));
        return new SplitCatalog(
                goals.stream()
                        .map(goal -> new SplitCatalog.Goal(goal.code(), goal.requiresTrainer(),
                                goal.splitPriorities().entrySet().stream()
                                        // Kiểu lịch đã ngừng dùng
                                        .filter(entry -> splitCodes.containsKey(entry.getKey()))
                                        .collect(Collectors.toMap(
                                                entry -> splitCodes.get(entry.getKey()),
                                                entry -> entry.getValue().intValue()))))
                        .toList(),
                splits.stream()
                        .map(split -> new SplitCatalog.Split(split.code(), split.allowedSessionCounts(),
                                split.minLevel(), split.maxLevel(), split.templates().stream()
                                        .map(template -> new SplitCatalog.Template(template.code(),
                                                template.category(),
                                                Set.copyOf(codes(muscles, template.muscleGroupIds()))))
                                        .toList()))
                        .toList());
    }

    private static SplitText textOf(WorkoutSplit split) {
        return new SplitText(split.id(), split.name(), split.description(), split.templates().stream()
                .collect(Collectors.toMap(SplitSessionTemplate::code, SplitSessionTemplate::name,
                        // Mã buổi có thể lặp lại trong một kiểu lịch, khi đó cùng tên
                        (first, second) -> first)));
    }

    private static List<String> codes(List<MuscleGroupInfo> muscles, Collection<Long> ids) {
        return muscles.stream().filter(muscle -> ids.contains(muscle.id())).map(MuscleGroupInfo::code).toList();
    }

    private static Set<String> codes(List<MuscleGroupInfo> muscles) {
        return muscles.stream().map(MuscleGroupInfo::code).collect(Collectors.toSet());
    }
}

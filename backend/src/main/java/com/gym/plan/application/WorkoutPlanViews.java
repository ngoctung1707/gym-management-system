package com.gym.plan.application;

import com.gym.body.AssessmentInfo;
import com.gym.body.BodyApi;
import com.gym.config.GymCalendar;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.exercise.ExerciseApi;
import com.gym.exercise.ExerciseInfo;
import com.gym.exercise.ExerciseSummary;
import com.gym.identity.AccountInfo;
import com.gym.identity.IdentityApi;
import com.gym.plan.domain.PlanSource;
import com.gym.plan.domain.SelectedExercise;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.plan.domain.WorkoutPlanExercise;
import com.gym.plan.domain.WorkoutPlanSession;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Dựng phần hiển thị của kế hoạch tập, chung cho hội viên và PT. Nơi gọi đã kiểm tra quyền và đang mở transaction. */
@Component
class WorkoutPlanViews {

    private final WorkoutSessionService sessions;
    private final ExerciseApi exercises;
    private final BodyApi body;
    private final IdentityApi accounts;
    private final SettingService settings;
    private final GymCalendar calendar;

    WorkoutPlanViews(
            WorkoutSessionService sessions,
            ExerciseApi exercises,
            BodyApi body,
            IdentityApi accounts,
            SettingService settings,
            GymCalendar calendar) {
        this.sessions = sessions;
        this.exercises = exercises;
        this.body = body;
        this.accounts = accounts;
        this.settings = settings;
        this.calendar = calendar;
    }

    List<WorkoutPlanSummaryView> summaries(List<WorkoutPlan> plans) {
        Map<Long, AccountInfo> reviewers = accounts.findAccounts(plans.stream()
                .map(WorkoutPlan::reviewedById).filter(Objects::nonNull).collect(Collectors.toSet()));
        return plans.stream().map(plan -> summary(plan, reviewers)).toList();
    }

    WorkoutPlanDetailView detail(WorkoutPlan plan) {
        Map<Long, ExerciseSummary> summaries = exercises.find(plan.sessions().stream()
                        .flatMap(session -> session.exercises().stream())
                        .map(WorkoutPlanExercise::exerciseId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(ExerciseInfo::id, ExerciseInfo::summary));
        Optional<AssessmentInfo> assessment =
                Optional.ofNullable(plan.bodyAssessmentId()).flatMap(body::findAssessment);
        return new WorkoutPlanDetailView(
                summary(plan),
                assessment.map(AssessmentInfo::measuredAt).orElse(null),
                assessment.map(AssessmentInfo::stale).orElse(false),
                disclaimerOf(plan.generatedBy()),
                plan.sessions().stream().map(session -> sessionView(session, summaries)).toList());
    }

    WorkoutPlanSummaryView summary(WorkoutPlan plan) {
        return summary(plan, plan.reviewedById() == null
                ? Map.of() : accounts.findAccounts(List.of(plan.reviewedById())));
    }

    private WorkoutPlanSummaryView summary(WorkoutPlan plan, Map<Long, AccountInfo> reviewers) {
        Integer totalWeeks = plan.totalWeeks();
        AccountInfo reviewer = plan.reviewedById() == null ? null : reviewers.get(plan.reviewedById());
        return new WorkoutPlanSummaryView(
                plan.id(),
                GoalRef.of(plan.goal()),
                plan.split().name(),
                plan.status(),
                plan.generatedBy(),
                plan.sessions().size(),
                plan.maxSessionMinutes(),
                plan.startDate(),
                plan.endDate(),
                plan.weekOn(calendar.today()),
                totalWeeks != null ? totalWeeks : settings.getInt(SettingKey.PLAN_CYCLE_WEEKS),
                sessions.nextSessionDate(plan).orElse(null),
                plan.reviewedAt(),
                reviewer == null ? null : reviewer.fullName(),
                plan.rejectReason(),
                plan.createdAt());
    }

    private static WorkoutPlanDetailView.Session sessionView(
            WorkoutPlanSession session, Map<Long, ExerciseSummary> summaries) {
        return new WorkoutPlanDetailView.Session(
                session.id(),
                session.template().id(),
                session.sessionOrder(),
                session.dayOfWeek(),
                session.template().name(),
                session.estimatedMinutes(),
                session.exercises().stream()
                        .map(exercise -> {
                            SelectedExercise target = exercise.target();
                            return new WorkoutPlanDetailView.Exercise(
                                    summaries.get(exercise.exerciseId()),
                                    exercise.orderInSession(),
                                    target.sets(),
                                    target.repMin(),
                                    target.repMax(),
                                    target.durationSeconds(),
                                    target.restSeconds(),
                                    exercise.overrideReason());
                        })
                        .toList());
    }

    private static String disclaimerOf(PlanSource source) {
        String author = switch (source) {
            case AI -> "do AI gợi ý";
            case RULE -> "do hệ thống gợi ý";
            case TRAINER -> "do huấn luyện viên soạn";
        };
        return "Kế hoạch này " + author + " dựa trên mục tiêu và chỉ số bạn cung cấp. Nó không thay thế tư vấn của bác sĩ"
                + (source == PlanSource.TRAINER ? "" : " hay huấn luyện viên")
                + ". Hãy dừng tập và nghỉ ngơi nếu thấy đau, chóng mặt hoặc khó thở.";
    }
}

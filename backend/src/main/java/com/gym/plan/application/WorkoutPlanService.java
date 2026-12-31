package com.gym.plan.application;

import com.gym.body.AssessmentInfo;
import com.gym.body.BodyApi;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.GymCalendar;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.exercise.ExerciseApi;
import com.gym.exercise.ExerciseInfo;
import com.gym.exercise.ExerciseSummary;
import com.gym.identity.AccountInfo;
import com.gym.identity.IdentityApi;
import com.gym.membership.MembershipApi;
import com.gym.plan.PlanPendingReview;
import com.gym.plan.domain.PlanSource;
import com.gym.plan.domain.PlanStatus;
import com.gym.plan.domain.SelectedExercise;
import com.gym.plan.domain.TrainingPreferences;
import com.gym.plan.domain.TrainingProfile;
import com.gym.plan.domain.TrainingProfileRepository;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.plan.domain.WorkoutPlanExercise;
import com.gym.plan.domain.WorkoutPlanRepository;
import com.gym.plan.domain.WorkoutPlanSession;
import com.gym.profile.ProfileApi;
import com.gym.profile.TrainerAssignments;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Kế hoạch tập của chính người đang đăng nhập: xem và áp dụng (UC-PLAN-03, 08). PT duyệt làm ở T1-10. */
@Service
public class WorkoutPlanService {

    /** Đổi câu trong {@link #disclaimerOf} thì đổi số này: {@code consent_record} giữ phiên bản đã hiện. */
    static final String DISCLAIMER_VERSION = "2026-12";

    private final WorkoutPlanRepository plans;
    private final TrainingProfileRepository trainingProfiles;
    private final PlanChecker checker;
    private final PlanDrafts drafts;
    private final PlanActivation activation;
    private final WorkoutSessionService sessions;
    private final ExerciseApi exercises;
    private final BodyApi body;
    private final ProfileApi profiles;
    private final TrainerAssignments assignments;
    private final IdentityApi accounts;
    private final MembershipApi memberships;
    private final SettingService settings;
    private final GymCalendar calendar;
    private final ApplicationEventPublisher events;

    WorkoutPlanService(
            WorkoutPlanRepository plans,
            TrainingProfileRepository trainingProfiles,
            PlanChecker checker,
            PlanDrafts drafts,
            PlanActivation activation,
            WorkoutSessionService sessions,
            ExerciseApi exercises,
            BodyApi body,
            ProfileApi profiles,
            TrainerAssignments assignments,
            IdentityApi accounts,
            MembershipApi memberships,
            SettingService settings,
            GymCalendar calendar,
            ApplicationEventPublisher events) {
        this.plans = plans;
        this.trainingProfiles = trainingProfiles;
        this.checker = checker;
        this.drafts = drafts;
        this.activation = activation;
        this.sessions = sessions;
        this.exercises = exercises;
        this.body = body;
        this.profiles = profiles;
        this.assignments = assignments;
        this.accounts = accounts;
        this.memberships = memberships;
        this.settings = settings;
        this.calendar = calendar;
        this.events = events;
    }

    /** Mới nhất trước. @param status {@code null} là mọi trạng thái */
    @Transactional(readOnly = true)
    public List<WorkoutPlanSummaryView> list(long userId, PlanStatus status) {
        List<WorkoutPlan> found = plans.findOwned(memberOf(userId), status);
        Map<Long, AccountInfo> reviewers = accounts.findAccounts(found.stream()
                .map(WorkoutPlan::reviewedById).filter(Objects::nonNull).collect(Collectors.toSet()));
        return found.stream().map(plan -> summary(plan, reviewers)).toList();
    }

    /** Kế hoạch của người khác coi như không có. */
    @Transactional(readOnly = true)
    public WorkoutPlanDetailView get(long userId, long planId) {
        WorkoutPlan plan = plans.findByIdAndMemberId(planId, memberOf(userId))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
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

    /**
     * Áp dụng bản nháp: có PT thì chờ duyệt, không có thì chạy từ ngày mai.
     *
     * @param disclaimerAccepted đã đánh dấu ô xác nhận lưu ý an toàn (NFR-04)
     */
    @Transactional
    public WorkoutPlanSummaryView apply(long userId, long planId, boolean disclaimerAccepted) {
        if (!disclaimerAccepted) {
            throw new BusinessException(ErrorCode.DISCLAIMER_REQUIRED);
        }
        long memberId = memberOf(userId);
        if (plans.findOwnerOf(planId).filter(owner -> owner == memberId).isEmpty()) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (memberships.lockActive(memberId).isEmpty()) {
            throw new BusinessException(ErrorCode.MEMBERSHIP_REQUIRED);
        }
        // Chỉ đọc kế hoạch sau khi đã khóa hội viên: hai lần bấm cùng lúc thì lần sau thấy trạng thái mới
        WorkoutPlan plan = plans.findByIdAndMemberId(planId, memberId).orElseThrow();
        if (plan.status() != PlanStatus.DRAFT) {
            throw new BusinessException(ErrorCode.PLAN_NOT_DRAFT);
        }
        if (!plans.findByMemberIdAndStatus(memberId, PlanStatus.PENDING_REVIEW).isEmpty()) {
            throw new BusinessException(ErrorCode.REVIEW_IN_PROGRESS);
        }
        TrainingPreferences preferences = trainingProfiles.findByMemberId(memberId)
                .map(TrainingProfile::preferences).orElseThrow();
        if (drafts.isExpired(plan) || checker.isOutdated(plan, preferences)) {
            throw new BusinessException(ErrorCode.PLAN_OUTDATED);
        }

        plan.acceptAvailableDays(preferences.availableDays());
        profiles.recordPlanDisclaimer(memberId, DISCLAIMER_VERSION);
        Optional<Long> trainerId = assignments.currentTrainer(memberId);
        if (trainerId.isPresent()) {
            plan.submitForReview();
            events.publishEvent(new PlanPendingReview(planId, memberId, trainerId.get()));
        } else {
            activation.activate(plan, calendar.today().plusDays(1));
        }
        return summary(plan);
    }

    private WorkoutPlanSummaryView summary(WorkoutPlan plan) {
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

    private long memberOf(long userId) {
        return profiles.findMemberId(userId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }
}

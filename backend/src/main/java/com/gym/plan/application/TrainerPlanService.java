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
import com.gym.exercise.ImpactLevel;
import com.gym.plan.PlanReviewed;
import com.gym.plan.domain.EditedExercise;
import com.gym.plan.domain.EditedSession;
import com.gym.plan.domain.ExerciseFacts;
import com.gym.plan.domain.IssueSeverity;
import com.gym.plan.domain.PlanIssue;
import com.gym.plan.domain.PlanStatus;
import com.gym.plan.domain.PlanValidator;
import com.gym.plan.domain.SplitSessionTemplate;
import com.gym.plan.domain.TrainerPlanChecker;
import com.gym.plan.domain.TrainerPlanChecker.Limits;
import com.gym.plan.domain.TrainerPlanChecker.Result;
import com.gym.plan.domain.TrainingPreferences;
import com.gym.plan.domain.TrainingProfile;
import com.gym.plan.domain.TrainingProfileRepository;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.plan.domain.WorkoutPlanRepository;
import com.gym.plan.domain.WorkoutPlanSession;
import com.gym.plan.domain.WorkoutSplit;
import com.gym.plan.domain.WorkoutSplitRepository;
import com.gym.profile.MemberContact;
import com.gym.profile.MemberInfo;
import com.gym.profile.ProfileApi;
import com.gym.profile.TrainerAssignments;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * PT xem, sửa, duyệt và trả lại kế hoạch của học viên mình đang phụ trách (UC-PLAN-07). Kế hoạch của học viên người khác
 * coi như không có.
 */
@Service
public class TrainerPlanService {

    private final WorkoutPlanRepository plans;
    private final WorkoutSplitRepository splits;
    private final TrainingProfileRepository trainingProfiles;
    private final TrainingProfileService profileViews;
    private final WorkoutPlanViews views;
    private final PlanActivation activation;
    private final ExerciseApi exercises;
    private final BodyApi body;
    private final ProfileApi profiles;
    private final TrainerAssignments assignments;
    private final SettingService settings;
    private final GymCalendar calendar;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    TrainerPlanService(
            WorkoutPlanRepository plans,
            WorkoutSplitRepository splits,
            TrainingProfileRepository trainingProfiles,
            TrainingProfileService profileViews,
            WorkoutPlanViews views,
            PlanActivation activation,
            ExerciseApi exercises,
            BodyApi body,
            ProfileApi profiles,
            TrainerAssignments assignments,
            SettingService settings,
            GymCalendar calendar,
            ApplicationEventPublisher events,
            Clock clock) {
        this.plans = plans;
        this.splits = splits;
        this.trainingProfiles = trainingProfiles;
        this.profileViews = profileViews;
        this.views = views;
        this.activation = activation;
        this.exercises = exercises;
        this.body = body;
        this.profiles = profiles;
        this.assignments = assignments;
        this.settings = settings;
        this.calendar = calendar;
        this.events = events;
        this.clock = clock;
    }

    /** Kế hoạch chờ mình duyệt, gửi trước đứng trước. */
    @Transactional(readOnly = true)
    public List<PlanReviewItemView> pending(long userId) {
        List<WorkoutPlan> waiting = plans.findPendingOf(assignments.membersOf(trainerOf(userId)));
        Map<Long, MemberContact> members =
                profiles.findContacts(waiting.stream().map(WorkoutPlan::memberId).toList());
        return waiting.stream()
                .map(plan -> new PlanReviewItemView(
                        plan.id(),
                        members.get(plan.memberId()),
                        plan.goal().name(),
                        plan.split().name(),
                        plan.sessions().size(),
                        plan.statusChangedAt(),
                        check(plan).view().issues().stream().map(PlanCheckView.Issue::message).toList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public TrainerPlanDetailView get(long userId, long planId) {
        long trainerId = trainerOf(userId);
        requireAssigned(trainerId, planId);
        return detail(visiblePlan(planId));
    }

    /** Kiểm tra bản đang sửa, không lưu. */
    @Transactional(readOnly = true)
    public PlanCheckView check(long userId, long memberId, long splitId, List<EditedSession> sessions) {
        if (!isAssigned(trainerOf(userId), memberId)) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_ASSIGNED);
        }
        WorkoutSplit split = splits.findById(splitId)
                .orElseThrow(() -> BusinessException.invalidField("splitId", "Kiểu lịch không tồn tại"));
        WorkoutPlan pending = plans.findByMemberIdAndStatus(memberId, PlanStatus.PENDING_REVIEW).stream()
                .findFirst().orElse(null);
        return check(memberId, pending, templatesOf(split, sessions), sessions).view();
    }

    /** Lưu bản sửa của kế hoạch đang chờ duyệt. Kiểu lịch và số buổi phải giữ nguyên. */
    @Transactional
    public TrainerPlanDetailView update(long userId, long planId, long splitId, List<EditedSession> sessions) {
        WorkoutPlan plan = lock(trainerOf(userId), planId);
        plan.requireEditable();
        requireSameLayout(plan, splitId, sessions);
        Checked checked = check(plan.memberId(), plan, templatesOf(plan), sessions);
        requireSavable(checked);

        plan.clearExercises();
        plans.flush();
        plan.edit(checked.sessions(), checked.result().estimatedMinutes(), checked.preferences());
        plans.flush();
        return detail(plan);
    }

    /**
     * Duyệt: kế hoạch chạy từ ngày mai, thay kế hoạch đang tập. Hồ sơ học viên có thể đã đổi sau khi gửi nên kiểm tra lại.
     *
     * @param comment nhận xét gửi kèm thông báo, có thể {@code null}
     */
    @Transactional
    public WorkoutPlanSummaryView approve(long userId, long planId, String comment) {
        long trainerId = trainerOf(userId);
        WorkoutPlan plan = lock(trainerId, planId);
        requirePending(plan);
        Checked checked = check(plan);
        requireSavable(checked);

        activation.approve(
                plan, userId, checked.preferences(), calendar.today().plusDays(1), clock.instant());
        events.publishEvent(new PlanReviewed(planId, plan.memberId(), trainerId, true, comment));
        return views.summary(plan);
    }

    @Transactional
    public WorkoutPlanSummaryView reject(long userId, long planId, String reason) {
        long trainerId = trainerOf(userId);
        WorkoutPlan plan = lock(trainerId, planId);
        Instant now = clock.instant();
        plan.reject(userId, reason, now);
        events.publishEvent(new PlanReviewed(planId, plan.memberId(), trainerId, false, reason));
        return views.summary(plan);
    }

    private TrainerPlanDetailView detail(WorkoutPlan plan) {
        long memberId = plan.memberId();
        MemberInfo member = profiles.findMember(memberId).orElseThrow();
        TrainingProfileView profile = profileViews.of(memberId);
        return new TrainerPlanDetailView(
                views.detail(plan),
                plan.split().id(),
                profiles.findContacts(List.of(memberId)).get(memberId),
                member.gender(),
                member.age(),
                profile,
                body.assessmentDetails(memberId).orElse(null),
                IntStream.rangeClosed(1, 7).filter(day -> !profile.availableDays().contains(day)).boxed().toList(),
                check(plan).view());
    }

    /** Kiểm tra kế hoạch như đang lưu. */
    private Checked check(WorkoutPlan plan) {
        return check(plan.memberId(), plan, templatesOf(plan), plan.sessions().stream()
                .map(session -> new EditedSession(session.template().id(), session.dayOfWeek(),
                        session.exercises().stream()
                                .map(exercise -> new EditedExercise(exercise.target(), exercise.overrideReason()))
                                .toList()))
                .toList());
    }

    /**
     * @param plan kế hoạch đang sửa, {@code null} khi chưa có
     * @param templates buổi mẫu của từng buổi
     */
    private Checked check(long memberId, WorkoutPlan plan, List<SplitSessionTemplate> templates,
            List<EditedSession> sessions) {
        TrainingPreferences preferences = trainingProfiles.findByMemberId(memberId)
                .map(TrainingProfile::preferences)
                .orElseThrow(() -> new BusinessException(ErrorCode.TRAINING_PROFILE_REQUIRED));
        Optional<AssessmentInfo> assessment = body.currentAssessment(memberId);
        Limits limits = new Limits(
                preferences.availableDays(),
                preferences.maxSessionMinutes(),
                preferences.injuredRegions(),
                assessment.map(AssessmentInfo::maxImpactLevel).orElse(ImpactLevel.HIGH),
                plan != null
                        && (plan.goal().id() != preferences.goalId() || plan.level() != preferences.level()),
                assessment.map(AssessmentInfo::stale).orElse(false));

        Map<Long, ExerciseInfo> used = exercises.find(sessions.stream()
                        .flatMap(session -> session.exercises().stream())
                        .map(exercise -> exercise.target().exerciseId()).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(ExerciseInfo::id, Function.identity()));
        Map<Long, ExerciseFacts> facts = used.values().stream()
                .map(PlanningReader::factsOf).collect(Collectors.toMap(ExerciseFacts::id, Function.identity()));
        requireWellFormed(sessions, facts);

        List<EditedSession> kept = sessions.stream().map(session -> withNeededReasons(session, limits, facts)).toList();
        Result result = TrainerPlanChecker.check(
                IntStream.range(0, kept.size())
                        .mapToObj(i -> new TrainerPlanChecker.Session(
                                WorkoutSessionService.musclesOf(templates.get(i)), kept.get(i)))
                        .toList(),
                limits, facts);
        return new Checked(preferences, kept, result, PlanCheckView.of(
                result, kept, limits, used, settings.getInt(SettingKey.BODY_METRIC_VALID_DAYS)));
    }

    /** Lý do ghi cho bài không bị cảnh báo thì bỏ. */
    private static EditedSession withNeededReasons(
            EditedSession session, Limits limits, Map<Long, ExerciseFacts> facts) {
        return new EditedSession(session.templateId(), session.dayOfWeek(), session.exercises().stream()
                .map(item -> limits.needsReason(facts.get(item.target().exerciseId()))
                        ? item : new EditedExercise(item.target(), null))
                .toList());
    }

    /** Những lỗi mà giao diện không để xảy ra, nên báo theo ô thay vì thành cảnh báo. */
    private static void requireWellFormed(List<EditedSession> sessions, Map<Long, ExerciseFacts> facts) {
        Set<Integer> days = new HashSet<>();
        for (int i = 0; i < sessions.size(); i++) {
            String session = "sessions[" + i + "].";
            if (!days.add(sessions.get(i).dayOfWeek())) {
                throw BusinessException.invalidField(session + "dayOfWeek", "Hai buổi trùng ngày");
            }
            Set<Long> ids = new HashSet<>();
            List<EditedExercise> items = sessions.get(i).exercises();
            for (int j = 0; j < items.size(); j++) {
                String exercise = session + "exercises[" + j + "].";
                ExerciseFacts found = facts.get(items.get(j).target().exerciseId());
                if (found == null) {
                    throw BusinessException.invalidField(exercise + "exerciseId", "Bài tập không tồn tại");
                }
                if (!ids.add(found.id())) {
                    throw BusinessException.invalidField(exercise + "exerciseId", "Bài bị lặp trong buổi");
                }
                if (!PlanValidator.isValidTarget(items.get(j).target(), found.measurementType())) {
                    throw BusinessException.invalidField(exercise + "sets",
                            "Bài này cần đúng số lần hoặc thời gian, số lần tối thiểu không quá tối đa");
                }
            }
        }
    }

    private static void requireSameLayout(WorkoutPlan plan, long splitId, List<EditedSession> sessions) {
        if (plan.split().id() != splitId) {
            throw BusinessException.invalidField("splitId", "Không đổi được kiểu lịch khi duyệt");
        }
        if (!sessions.stream().map(EditedSession::templateId).toList()
                .equals(templatesOf(plan).stream().map(SplitSessionTemplate::id).toList())) {
            throw BusinessException.invalidField("sessions", "Không đổi được số buổi và thứ tự buổi khi duyệt");
        }
    }

    /** Lưu và duyệt dùng chung một điều kiện. */
    private static void requireSavable(Checked checked) {
        PlanCheckView view = checked.view();
        if (view.canSave()) {
            return;
        }
        PlanIssue worst = checked.result().issues().getFirst();
        ErrorCode code = worst.severity() == IssueSeverity.BLOCKING
                ? switch (worst.code()) {
                    case REST_DAY_LOCKED -> ErrorCode.REST_DAY_LOCKED;
                    case RECOVERY_CONFLICT -> ErrorCode.RECOVERY_CONFLICT;
                    case EXERCISE_UNAVAILABLE -> ErrorCode.EXERCISE_UNAVAILABLE;
                    default -> throw new IllegalStateException("Không chặn vì " + worst.code());
                }
                : ErrorCode.OVERRIDE_REASON_REQUIRED;
        throw new BusinessException(code, null, Map.of("issues", view.issues()));
    }

    private static void requirePending(WorkoutPlan plan) {
        if (plan.status() != PlanStatus.PENDING_REVIEW) {
            throw new BusinessException(ErrorCode.PLAN_NOT_PENDING_REVIEW);
        }
    }

    private static List<SplitSessionTemplate> templatesOf(WorkoutPlan plan) {
        return plan.sessions().stream().map(WorkoutPlanSession::template).toList();
    }

    private static List<SplitSessionTemplate> templatesOf(WorkoutSplit split, List<EditedSession> sessions) {
        Map<Long, SplitSessionTemplate> known = split.templates().stream()
                .collect(Collectors.toMap(SplitSessionTemplate::id, Function.identity()));
        return IntStream.range(0, sessions.size())
                .mapToObj(i -> Optional.ofNullable(known.get(sessions.get(i).templateId()))
                        .orElseThrow(() -> BusinessException.invalidField(
                                "sessions[" + i + "].templateId", "Buổi không thuộc kiểu lịch này")))
                .toList();
    }

    /** Khóa học viên rồi mới đọc phân công và kế hoạch: Admin có thể đang đổi PT, hoặc PT bấm hai lần. */
    private WorkoutPlan lock(long trainerId, long planId) {
        profiles.lockMember(requireAssigned(trainerId, planId));
        requireAssigned(trainerId, planId);
        return visiblePlan(planId);
    }

    /** @return hội viên của kế hoạch */
    private long requireAssigned(long trainerId, long planId) {
        return plans.findOwnerOf(planId).filter(memberId -> isAssigned(trainerId, memberId))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private boolean isAssigned(long trainerId, long memberId) {
        return assignments.currentTrainer(memberId).filter(current -> current == trainerId).isPresent();
    }

    private WorkoutPlan visiblePlan(long planId) {
        return plans.findById(planId).filter(WorkoutPlan::isVisibleToTrainer)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private long trainerOf(long userId) {
        return profiles.findTrainerId(userId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    /** @param sessions bản đã bỏ lý do thừa */
    private record Checked(
            TrainingPreferences preferences, List<EditedSession> sessions, Result result, PlanCheckView view) {
    }
}

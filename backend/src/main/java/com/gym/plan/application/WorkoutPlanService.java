package com.gym.plan.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.GymCalendar;
import com.gym.membership.MembershipApi;
import com.gym.plan.PlanPendingReview;
import com.gym.plan.domain.PlanStatus;
import com.gym.plan.domain.TrainingPreferences;
import com.gym.plan.domain.TrainingProfile;
import com.gym.plan.domain.TrainingProfileRepository;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.plan.domain.WorkoutPlanRepository;
import com.gym.profile.ProfileApi;
import com.gym.profile.TrainerAssignments;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Kế hoạch tập của chính người đang đăng nhập: xem và áp dụng (UC-PLAN-03, 08). */
@Service
public class WorkoutPlanService {

    /** Đổi câu trong {@link WorkoutPlanViews} thì đổi số này: {@code consent_record} giữ phiên bản đã hiện. */
    static final String DISCLAIMER_VERSION = "2026-12";

    private final WorkoutPlanRepository plans;
    private final TrainingProfileRepository trainingProfiles;
    private final WorkoutPlanViews views;
    private final PlanChecker checker;
    private final PlanDrafts drafts;
    private final PlanActivation activation;
    private final ProfileApi profiles;
    private final TrainerAssignments assignments;
    private final MembershipApi memberships;
    private final GymCalendar calendar;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    WorkoutPlanService(
            WorkoutPlanRepository plans,
            TrainingProfileRepository trainingProfiles,
            WorkoutPlanViews views,
            PlanChecker checker,
            PlanDrafts drafts,
            PlanActivation activation,
            ProfileApi profiles,
            TrainerAssignments assignments,
            MembershipApi memberships,
            GymCalendar calendar,
            ApplicationEventPublisher events,
            Clock clock) {
        this.plans = plans;
        this.trainingProfiles = trainingProfiles;
        this.views = views;
        this.checker = checker;
        this.drafts = drafts;
        this.activation = activation;
        this.profiles = profiles;
        this.assignments = assignments;
        this.memberships = memberships;
        this.calendar = calendar;
        this.events = events;
        this.clock = clock;
    }

    /** Mới nhất trước. @param status {@code null} là mọi trạng thái */
    @Transactional(readOnly = true)
    public List<WorkoutPlanSummaryView> list(long userId, PlanStatus status) {
        return views.summaries(plans.findOwned(memberOf(userId), status));
    }

    /** Kế hoạch của người khác coi như không có. */
    @Transactional(readOnly = true)
    public WorkoutPlanDetailView get(long userId, long planId) {
        WorkoutPlan plan = plans.findByIdAndMemberId(planId, memberOf(userId))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        return views.detail(plan);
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
            plan.submitForReview(clock.instant());
            events.publishEvent(new PlanPendingReview(planId, memberId, trainerId.get()));
        } else {
            activation.activate(plan, calendar.today().plusDays(1));
        }
        return views.summary(plan);
    }

    private long memberOf(long userId) {
        return profiles.findMemberId(userId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }
}

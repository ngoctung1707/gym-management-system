package com.gym.plan.application;

import com.gym.body.AssessmentInfo;
import com.gym.body.BodyApi;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.GymCalendar;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.exercise.ImpactLevel;
import com.gym.membership.MembershipApi;
import com.gym.plan.domain.GenerationType;
import com.gym.plan.domain.PlanGeneration;
import com.gym.plan.domain.PlanGenerationRepository;
import com.gym.plan.domain.SplitOption;
import com.gym.plan.domain.SplitOptions;
import com.gym.plan.domain.TrainingProfileRepository;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Chọn kiểu lịch và gửi yêu cầu tạo kế hoạch tập (UC-PLAN-03). */
@Service
public class PlanGenerationService {

    private final PlanGenerationRepository generations;
    private final TrainingProfileRepository trainingProfiles;
    private final PlanningReader reader;
    private final BodyApi body;
    private final ProfileApi profiles;
    private final MembershipApi memberships;
    private final SettingService settings;
    private final GymCalendar calendar;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    PlanGenerationService(
            PlanGenerationRepository generations,
            TrainingProfileRepository trainingProfiles,
            PlanningReader reader,
            BodyApi body,
            ProfileApi profiles,
            MembershipApi memberships,
            SettingService settings,
            GymCalendar calendar,
            ApplicationEventPublisher events,
            Clock clock) {
        this.generations = generations;
        this.trainingProfiles = trainingProfiles;
        this.reader = reader;
        this.body = body;
        this.profiles = profiles;
        this.memberships = memberships;
        this.settings = settings;
        this.calendar = calendar;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SplitOptionsView splitOptions(long userId) {
        long memberId = memberOf(userId);
        return SplitOptionsView.of(planningOf(memberId, body.currentAssessment(memberId)
                .map(AssessmentInfo::maxImpactLevel).orElse(ImpactLevel.HIGH)));
    }

    /** @param splitId {@code null} thì lấy kiểu lịch đề xuất */
    @Transactional
    public PlanGenerationView request(long userId, Long splitId) {
        long memberId = memberOf(userId);
        // Khóa hội viên, nên bấm hai lần thì lần sau thấy yêu cầu của lần trước
        boolean hasMembership = memberships.lockActive(memberId).isPresent();
        generations.findOpen(memberId, GenerationType.WORKOUT).ifPresent(running -> {
            throw new BusinessException(ErrorCode.GENERATION_IN_PROGRESS, null, Map.of("generationId", running.id()));
        });
        // Người dưới 18 tuổi không đăng nhập được; xét lại ở đây vì không được dùng AI (BR-50)
        if (!profiles.findMember(memberId).orElseThrow().appEligible()) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (!hasMembership) {
            throw new BusinessException(ErrorCode.MEMBERSHIP_REQUIRED);
        }
        AssessmentInfo assessment = body.currentAssessment(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BODY_METRIC_REQUIRED));
        Planning planning = planningOf(memberId, assessment.maxImpactLevel());
        SplitOptions options = planning.options();
        if (options.requiresTrainer()) {
            throw new BusinessException(ErrorCode.GOAL_REQUIRES_TRAINER);
        }
        long chosen = splitId != null ? splitId : options.options().stream()
                .filter(SplitOption::recommended).findFirst()
                .map(option -> planning.splits().get(option.split().code()).id()).orElseThrow();
        if (planning.option(chosen).isEmpty()) {
            throw new BusinessException(ErrorCode.SPLIT_NOT_ELIGIBLE);
        }
        requireWithinDailyLimit(memberId);

        PlanGeneration generation =
                generations.save(PlanGeneration.workout(memberId, chosen, clock.instant()));
        events.publishEvent(new PlanGenerationWorker.Queued(generation.id()));
        return PlanGenerationView.of(generation);
    }

    /** Yêu cầu của người khác coi như không có. */
    @Transactional(readOnly = true)
    public PlanGenerationView get(long userId, long generationId) {
        return generations.findByIdAndMemberId(generationId, memberOf(userId))
                .map(PlanGenerationView::of)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    /** Mục tiêu đã ngừng dùng thì coi như chưa khai: hội viên phải chọn lại. */
    private Planning planningOf(long memberId, ImpactLevel maxImpactLevel) {
        return trainingProfiles.findByMemberId(memberId)
                .map(profile -> reader.read(profile.preferences(), maxImpactLevel))
                .filter(planning -> planning.goalCode() != null)
                .orElseThrow(() -> new BusinessException(ErrorCode.TRAINING_PROFILE_REQUIRED));
    }

    private void requireWithinDailyLimit(long memberId) {
        LocalDate today = calendar.today();
        long used = generations.countRequests(memberId, GenerationType.WORKOUT,
                today.atStartOfDay(clock.getZone()).toInstant(),
                today.plusDays(1).atStartOfDay(clock.getZone()).toInstant());
        if (used >= settings.getInt(SettingKey.PLAN_GENERATIONS_PER_DAY)) {
            throw new BusinessException(ErrorCode.RATE_LIMITED);
        }
    }

    private long memberOf(long userId) {
        return profiles.findMemberId(userId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }
}

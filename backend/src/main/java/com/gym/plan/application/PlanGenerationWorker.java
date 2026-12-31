package com.gym.plan.application;

import com.gym.body.AssessmentInfo;
import com.gym.body.BodyApi;
import com.gym.config.ErrorCode;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.plan.application.PlanDrafts.Owner;
import com.gym.plan.application.PlanExerciseSelector.Selection;
import com.gym.plan.domain.AiPlanPort;
import com.gym.plan.domain.PlanGeneration;
import com.gym.plan.domain.PlanGenerationRepository;
import com.gym.plan.domain.SplitOption;
import com.gym.plan.domain.TrainingProfile;
import com.gym.plan.domain.TrainingProfileRepository;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Phần chạy nền của việc tạo kế hoạch (01 mục 8.2): đọc dữ liệu trong một transaction, đóng lại, chọn bài, rồi lưu kết quả
 * trong một transaction khác.
 */
@Component
class PlanGenerationWorker implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(PlanGenerationWorker.class);

    private final PlanGenerationRepository generations;
    private final TrainingProfileRepository trainingProfiles;
    private final PlanningReader reader;
    private final PlanExerciseSelector selector;
    private final PlanDrafts drafts;
    private final AiPlanPort ai;
    private final BodyApi body;
    private final ProfileApi profiles;
    private final SettingService settings;
    private final TransactionTemplate transaction;
    private final TaskExecutor executor;
    private final Clock clock;

    PlanGenerationWorker(
            PlanGenerationRepository generations,
            TrainingProfileRepository trainingProfiles,
            PlanningReader reader,
            PlanExerciseSelector selector,
            PlanDrafts drafts,
            AiPlanPort ai,
            BodyApi body,
            ProfileApi profiles,
            SettingService settings,
            TransactionTemplate transaction,
            @Qualifier(PlanGenerationConfiguration.GENERATIONS) TaskExecutor executor,
            Clock clock) {
        this.generations = generations;
        this.trainingProfiles = trainingProfiles;
        this.reader = reader;
        this.selector = selector;
        this.drafts = drafts;
        this.ai = ai;
        this.body = body;
        this.profiles = profiles;
        this.settings = settings;
        this.transaction = transaction;
        this.executor = executor;
        this.clock = clock;
    }

    /** Yêu cầu còn dở của lần chạy trước không còn luồng nào làm. Chạy trước khi máy chủ web nhận yêu cầu. */
    @Override
    public void afterSingletonsInstantiated() {
        failUnfinished();
    }

    void failUnfinished() {
        transaction.executeWithoutResult(status -> generations.findAllOpen().forEach(generation ->
                generation.fail(ErrorCode.INTERNAL_ERROR.name(), "SERVER_RESTARTED", clock.instant())));
    }

    /** Sau khi yêu cầu đã lưu xong, để luồng nền chắc chắn đọc thấy. */
    @TransactionalEventListener
    void on(Queued event) {
        executor.execute(() -> run(event.generationId()));
    }

    /** Mọi lỗi đều đóng yêu cầu lại, nếu không hội viên không bao giờ tạo lại được. */
    void run(long generationId) {
        try {
            Work work = transaction.execute(status -> start(generationId));
            Selection selection = selector.select(work.planning().requestFor(work.option()),
                    work.planning().namesFor(work.option()), work.planning().exercises(), work.maxAiCalls());
            transaction.executeWithoutResult(status -> finish(generationId, work, selection));
        } catch (RuntimeException | Error e) {
            log.error("Tạo kế hoạch lỗi ở yêu cầu {}", generationId, e);
            transaction.executeWithoutResult(status -> generations.findById(generationId)
                    .filter(PlanGeneration::isOpen)
                    .ifPresent(generation -> generation.fail(
                            ErrorCode.INTERNAL_ERROR.name(), e.getClass().getSimpleName(), clock.instant())));
        }
    }

    private Work start(long generationId) {
        PlanGeneration generation = generations.findById(generationId).orElseThrow();
        generation.start();
        long memberId = generation.memberId();
        TrainingProfile profile = trainingProfiles.findByMemberId(memberId).orElseThrow();
        AssessmentInfo assessment = body.currentAssessment(memberId).orElseThrow();
        Planning planning = reader.read(profile.preferences(), assessment.maxImpactLevel());
        SplitOption option = planning.option(generation.splitId())
                .orElseThrow(() -> new IllegalStateException("Hồ sơ đã đổi sau khi gửi yêu cầu"));
        return new Work(
                new Owner(memberId, profiles.findMember(memberId).orElseThrow().userId()),
                planning, option, assessment.id(), settings.getInt(SettingKey.PLAN_AI_MAX_RETRIES));
    }

    private void finish(long generationId, Work work, Selection selection) {
        profiles.lockMember(work.owner().memberId());
        PlanGeneration generation = generations.findById(generationId).orElseThrow();
        if (selection.aiCalls() > 0) {
            generation.recordAi(ai.engine().provider(), ai.engine().model(), selection.aiCalls());
        }
        if (selection.failure() != null) {
            generation.fail(selection.failure().name(), selection.fallbackReason(), clock.instant());
            return;
        }
        WorkoutPlan plan = drafts.replace(work.owner(), work.planning(), work.option(), work.assessmentId(),
                selection.sessions(), selection.source(), clock.instant());
        generation.succeed(plan.id(), selection.fallbackReason(), clock.instant());
    }

    /** Yêu cầu vừa được ghi, chờ luồng nền. */
    record Queued(long generationId) {
    }

    private record Work(Owner owner, Planning planning, SplitOption option, long assessmentId, int maxAiCalls) {
    }
}

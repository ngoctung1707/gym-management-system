package com.gym.plan.application;

import com.gym.config.ExternalCalls;
import com.gym.plan.domain.AiPlanPort;
import com.gym.plan.domain.AiUnavailableException;
import com.gym.plan.domain.ExerciseFacts;
import com.gym.plan.domain.ExerciseSelectionRequest;
import com.gym.plan.domain.PlanSource;
import com.gym.plan.domain.PlanValidator;
import com.gym.plan.domain.PlanViolation;
import com.gym.plan.domain.RuleBasedExerciseSelector;
import com.gym.plan.domain.RuleSelection;
import com.gym.plan.domain.SelectedExercise;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Chọn bài: nhờ AI trước, AI không cho kết quả hợp lệ kịp giờ thì dùng bộ quy tắc (BR-18, 46). Không gọi khi đang mở
 * transaction.
 */
@Component
class PlanExerciseSelector {

    private static final Logger log = LoggerFactory.getLogger(PlanExerciseSelector.class);

    private final AiPlanPort ai;
    private final ExecutorService aiCalls;
    private final Duration aiTimeout;

    /**
     * @param aiCalls không được giới hạn số luồng: luồng nền ngồi chờ kết quả ở đây, chung một nhóm có hạn thì vài yêu cầu
     *     cùng lúc sẽ chờ nhau mãi
     * @param aiTimeout hạn của mọi lần gọi AI cộng lại. Cả lượt tối đa 45 giây (05 mục 7.6), phần còn lại dành cho bộ quy
     *     tắc và việc lưu
     */
    PlanExerciseSelector(
            AiPlanPort ai,
            @Qualifier(PlanGenerationConfiguration.AI_CALLS) ExecutorService aiCalls,
            @Value("${gym.plan.ai-timeout}") Duration aiTimeout) {
        this.ai = ai;
        this.aiCalls = aiCalls;
        this.aiTimeout = aiTimeout;
    }

    /** @param maxAiCalls tổng số lần gọi AI, không phải số lần gọi lại */
    Selection select(ExerciseSelectionRequest request, AiPlanPort.Names names,
            Map<Long, ExerciseFacts> exercises, int maxAiCalls) {
        // GeminiClient chạy ở luồng khác nên không thấy transaction của luồng đang chờ này
        ExternalCalls.requireNoTransaction("Gemini");
        AtomicInteger calls = new AtomicInteger();
        Future<AiAnswer> pending = aiCalls.submit(() -> askAi(request, names, exercises, maxAiCalls, calls));
        String fallbackReason;
        try {
            AiAnswer answer = pending.get(aiTimeout.toMillis(), TimeUnit.MILLISECONDS);
            if (answer.sessions() != null) {
                return new Selection(answer.sessions(), PlanSource.AI, calls.get(), null, null);
            }
            fallbackReason = answer.problem();
        } catch (TimeoutException e) {
            pending.cancel(true);
            fallbackReason = "AI_TIMEOUT";
        } catch (ExecutionException e) {
            log.error("Lỗi ngoài dự kiến khi nhờ AI chọn bài", e.getCause());
            fallbackReason = "AI_ERROR";
        } catch (InterruptedException e) {
            pending.cancel(true);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Đang tắt máy chủ, dừng tạo kế hoạch");
        }
        log.warn("Dùng bộ quy tắc chọn bài: {} sau {} lần gọi AI", fallbackReason, calls.get());
        RuleSelection rule = RuleBasedExerciseSelector.select(request);
        if (rule.failure() == null) {
            requireValid(rule.sessions(), request, exercises);
        }
        return new Selection(rule.sessions(), PlanSource.RULE, calls.get(), rule.failure(), fallbackReason);
    }

    /** Sai thì gọi lại kèm lỗi của lần trước. AI không trả lời được thì thôi ngay, không tốn thêm thời gian. */
    private AiAnswer askAi(ExerciseSelectionRequest request, AiPlanPort.Names names,
            Map<Long, ExerciseFacts> exercises, int maxCalls, AtomicInteger calls) {
        List<PlanViolation> violations = List.of();
        while (calls.get() < maxCalls && !Thread.currentThread().isInterrupted()) {
            calls.incrementAndGet();
            List<List<SelectedExercise>> sessions;
            try {
                sessions = ai.selectExercises(request, names, violations);
            } catch (AiUnavailableException e) {
                return new AiAnswer(null, "AI_UNAVAILABLE");
            }
            violations = PlanValidator.validate(sessions, request, exercises);
            if (violations.isEmpty()) {
                return new AiAnswer(sessions, null);
            }
        }
        return new AiAnswer(null, violations.stream()
                .map(violation -> violation.code().name()).distinct().sorted()
                .collect(Collectors.joining(",", "AI_REJECTED:", "")));
    }

    /** Buổi quá ngắn thì không đủ chỗ cho mọi nhóm cơ cần cải thiện: chấp nhận, còn hơn không có kế hoạch. */
    private static void requireValid(List<List<SelectedExercise>> sessions, ExerciseSelectionRequest request,
            Map<Long, ExerciseFacts> exercises) {
        List<PlanViolation> violations = PlanValidator.validate(sessions, request, exercises).stream()
                .filter(violation -> violation.code() != PlanViolation.Code.FOCUS_NOT_COVERED)
                .toList();
        if (!violations.isEmpty()) {
            throw new IllegalStateException("Bộ quy tắc ra kế hoạch không hợp lệ: " + violations);
        }
    }

    /** @param sessions {@code null} khi không dùng được, lúc đó {@code problem} là lý do */
    private record AiAnswer(List<List<SelectedExercise>> sessions, String problem) {
    }

    /**
     * @param failure {@code null} khi chọn được
     * @param fallbackReason vì sao không dùng kết quả của AI, chỉ gồm mã; {@code null} khi AI chọn
     */
    record Selection(
            List<List<SelectedExercise>> sessions,
            PlanSource source,
            int aiCalls,
            RuleSelection.Failure failure,
            String fallbackReason) {
    }
}

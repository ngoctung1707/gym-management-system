package com.gym.plan.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.Level;
import com.gym.plan.PlanTestSupport.FakeAi;
import com.gym.plan.domain.AiPlanPort.Names;
import com.gym.plan.domain.ExerciseSelectionRequest;
import com.gym.plan.domain.PlanSource;
import com.gym.plan.domain.RuleSelection;
import com.gym.plan.domain.SplitCatalog;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Hạn tổng và lỗi của AI. Phần còn lại chạy với CSDL thật ở {@code PlanGenerationApiTests}. */
@Timeout(20)
class PlanExerciseSelectorTests {

    private static final Names NAMES = new Names(Map.of(), Map.of());

    private final ExecutorService aiCalls = Executors.newVirtualThreadPerTaskExecutor();
    private final FakeAi ai = new FakeAi();

    @AfterEach
    void stop() {
        aiCalls.shutdownNow();
    }

    /** Hạn tính cho cả lượt và cuộc gọi đang dở bị ngắt, không chạy tiếp ở phía sau. */
    @Test
    void aiTreoThiHuyVaDungBoQuyTac() throws Exception {
        CountDownLatch interrupted = new CountDownLatch(1);
        ai.answer(request -> {
            try {
                Thread.sleep(60_000);
            } catch (InterruptedException e) {
                interrupted.countDown();
                throw e;
            }
            return List.of();
        });

        assertThat(select(Duration.ofMillis(300))).satisfies(selection -> {
            assertThat(selection.source()).isEqualTo(PlanSource.RULE);
            assertThat(selection.fallbackReason()).isEqualTo("AI_TIMEOUT");
            assertThat(selection.aiCalls()).isOne();
        });
        assertThat(interrupted.await(5, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    void loiLaCuaAiCungDungBoQuyTac() {
        ai.answer(request -> {
            throw new NullPointerException();
        });

        assertThat(select(Duration.ofSeconds(10)).fallbackReason()).isEqualTo("AI_ERROR");
    }

    @Test
    void boQuyTacCungKhongDuBai() {
        ai.answer(request -> List.of());

        assertThat(select(Duration.ofSeconds(10)).failure()).isEqualTo(RuleSelection.Failure.NOT_ENOUGH_EXERCISES);
    }

    @Test
    void khongChayKhiDangMoTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            assertThatIllegalStateException().isThrownBy(() -> select(Duration.ofSeconds(1)));
        } finally {
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
        assertThat(ai.requests).isEmpty();
    }

    private PlanExerciseSelector.Selection select(Duration timeout) {
        ExerciseSelectionRequest request = new ExerciseSelectionRequest("FAT_LOSS", Level.BEGINNER,
                List.of(new ExerciseSelectionRequest.Session(
                        new SplitCatalog.Template("FB_A", ExerciseCategory.STRENGTH, Set.of("QUADS")), List.of())), List.of(), Set.of(), 60);
        return new PlanExerciseSelector(ai, aiCalls, timeout).select(request, NAMES, Map.of(), 3);
    }
}

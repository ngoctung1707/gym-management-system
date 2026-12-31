package com.gym.plan.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.LiveReport;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.plan.domain.AiPlanPort.Names;
import com.gym.plan.domain.AiUnavailableException;
import com.gym.plan.domain.AlgorithmCases;
import com.gym.plan.domain.CandidateFilter;
import com.gym.plan.domain.ExerciseFacts;
import com.gym.plan.domain.ExerciseSelectionRequest;
import com.gym.plan.domain.PlanValidator;
import com.gym.plan.domain.PlanViolation;
import com.gym.plan.domain.SelectedExercise;
import com.gym.plan.domain.SplitOption;
import com.gym.plan.domain.SplitSchedulingService;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Đo thời gian Gemini chọn bài với dữ liệu cỡ thật: 92 bài và kiểu lịch của danh mục khởi tạo. Hạn chờ để 40 giây, dài hơn
 * hạn 20 giây của ứng dụng, để biết thời gian thật chứ không chỉ biết là quá hạn.
 */
class GeminiAiPlanAdapterLiveTests {

    private static final int ROUNDS = 2;
    private static final Duration APP_LIMIT = Duration.ofSeconds(20);

    private static final List<Scenario> SCENARIOS = List.of(
            new Scenario("Toan than 3 buoi, moi tap, 45 phut",
                    "FAT_LOSS", Level.BEGINNER, Set.of(1, 3, 5), "FULL_BODY", 45, List.of("GLUTES")),
            new Scenario("Toan than 3 buoi, nang cao, 60 phut",
                    "MAINTENANCE", Level.ADVANCED, Set.of(1, 3, 5), "FULL_BODY", 60, List.of()),
            new Scenario("Tren - Duoi 4 buoi, trung cap, 60 phut",
                    "MUSCLE_GAIN", Level.INTERMEDIATE, Set.of(1, 2, 4, 5), "UPPER_LOWER", 60, List.of("CHEST")),
            new Scenario("Day - Keo - Chan 6 buoi, nang cao, 90 phut",
                    "MUSCLE_GAIN", Level.ADVANCED, Set.of(1, 2, 3, 4, 5, 6), "PPL", 90, List.of()));

    /** Chạy cùng các kiểm thử khác: hỏng ở đây thì lần đo thật không còn đúng cỡ dữ liệu. */
    @Test
    void duLieuDoDungCoThat() {
        Map<Long, ExerciseFacts> exercises = AlgorithmCases.exercisesById();
        assertThat(SCENARIOS).allSatisfy(scenario -> {
            ExerciseSelectionRequest request = scenario.request(exercises);
            assertThat(request.sessions()).hasSizeGreaterThanOrEqualTo(3)
                    .allSatisfy(session -> assertThat(session.candidates()).hasSizeGreaterThan(5));
            assertThat(GeminiAiPlanAdapter.inputOf(request, namesOf(request), List.of()))
                    .doesNotContain("\"name\":null").hasSizeGreaterThan(8_000);
        });
        ExerciseSelectionRequest largest = SCENARIOS.get(1).request(exercises);
        assertThat(GeminiAiPlanAdapter.inputOf(largest, namesOf(largest), List.of())).hasSizeGreaterThan(25_000);
    }

    @Test
    @Tag("live")
    void doThoiGianChonBaiVoiDuLieuThat() {
        AtomicInteger busy = new AtomicInteger();
        GeminiAiPlanAdapter adapter = new GeminiAiPlanAdapter(new GeminiClient(
                "https://generativelanguage.googleapis.com",
                LiveReport.env("GEMINI_API_KEY"), LiveReport.env("GEMINI_MODEL"), Duration.ofSeconds(40), () -> {
                    busy.incrementAndGet();
                    return Duration.ofMillis(1500);
                }));
        Map<Long, ExerciseFacts> exercises = AlgorithmCases.exercisesById();
        List<Long> times = new ArrayList<>();
        int valid = 0;

        for (Scenario scenario : SCENARIOS) {
            ExerciseSelectionRequest request = scenario.request(exercises);
            Names names = namesOf(request);
            LiveReport.print(scenario.title() + ": gui "
                    + GeminiAiPlanAdapter.inputOf(request, names, List.of()).length() + " ky tu");
            for (int round = 1; round <= ROUNDS; round++) {
                int busyBefore = busy.get();
                long started = System.nanoTime();
                String result;
                try {
                    List<List<SelectedExercise>> selection = adapter.selectExercises(request, names, List.of());
                    List<PlanViolation> violations = PlanValidator.validate(selection, request, exercises);
                    times.add(millisSince(started));
                    if (violations.isEmpty()) {
                        valid++;
                    }
                    result = violations.isEmpty() ? "hop le" : "bi loai: " + summary(violations);
                } catch (AiUnavailableException e) {
                    result = "KHONG CO KET QUA, " + e.getMessage();
                }
                LiveReport.print("  lan " + round + ": " + millisSince(started) + " ms, " + result
                        + (busy.get() > busyBefore ? " (Google ban, da goi lai)" : ""));
            }
        }

        int calls = SCENARIOS.size() * ROUNDS;
        LiveReport.print("GEMINI CO THAT: " + times.size() + "/" + calls + " lan co ket qua, " + valid
                + " lan hop le ngay, " + times.stream().filter(time -> time > APP_LIMIT.toMillis()).count()
                + " lan qua 20 giay" + (times.isEmpty() ? "" : ". Nhanh nhat " + times.stream().min(Long::compare).get()
                + " ms, giua " + times.stream().sorted().toList().get(times.size() / 2)
                + " ms, cham nhat " + times.stream().max(Long::compare).get() + " ms"));
        assertThat(times).as("so lan co ket qua").isNotEmpty();
    }

    /** Ví dụ {@code DURATION_EXCEEDED x2, EXERCISE_COUNT x1}. */
    private static String summary(List<PlanViolation> violations) {
        return violations.stream()
                .collect(Collectors.groupingBy(PlanViolation::code, TreeMap::new, Collectors.counting()))
                .entrySet().stream().map(entry -> entry.getKey() + " x" + entry.getValue())
                .collect(Collectors.joining(", "));
    }

    private static Names namesOf(ExerciseSelectionRequest request) {
        return new Names(
                request.sessions().stream().map(session -> session.template().code()).distinct()
                        .collect(Collectors.toMap(Function.identity(), AlgorithmCases::templateNameOf)),
                request.sessions().stream().flatMap(session -> session.candidates().stream())
                        .map(ExerciseFacts::id).distinct()
                        .collect(Collectors.toMap(Function.identity(), AlgorithmCases::nameOf)));
    }

    private static long millisSince(long started) {
        return Duration.ofNanos(System.nanoTime() - started).toMillis();
    }

    private record Scenario(String title, String goal, Level level, Set<Integer> days, String split, int minutes,
            List<String> focus) {

        ExerciseSelectionRequest request(Map<Long, ExerciseFacts> exercises) {
            SplitOption option = new SplitSchedulingService(AlgorithmCases.seedCatalog(), AlgorithmCases.MAX_SESSIONS)
                    .determineSplitOptions(goal, level, days, null).options().stream()
                    .filter(found -> found.split().code().equals(split)).findFirst().orElseThrow();
            CandidateFilter filter = new CandidateFilter(Set.of(), ImpactLevel.HIGH);
            return new ExerciseSelectionRequest(goal, level, option.sessions().stream()
                    .map(placed -> new ExerciseSelectionRequest.Session(
                            placed.template(), filter.forSession(placed.template(), level, exercises.values())))
                    .toList(), focus, Set.of(), minutes);
        }
    }
}

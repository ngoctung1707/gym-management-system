package com.gym.plan.infrastructure;

import com.gym.plan.domain.AiPlanPort;
import com.gym.plan.domain.ExerciseFacts;
import com.gym.plan.domain.ExerciseSelectionRequest;
import com.gym.plan.domain.PlanViolation;
import com.gym.plan.domain.SelectedExercise;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Đổi yêu cầu chọn bài sang JSON cho Gemini và đọc lại kết quả.
 *
 * <p>Chỉ gửi đúng các trường ở 05 mục 7.3. Không thêm trường nào nói về hội viên, kể cả chống chỉ định và mức va đập của
 * bài: hai thứ đó làm lộ chấn thương và chỉ số cơ thể. Bài không hợp đã được lọc trước.
 */
@Component
class GeminiAiPlanAdapter implements AiPlanPort {

    private static final String INSTRUCTION = """
            Bạn chọn bài tập cho các buổi tập đã có lịch sẵn. Chỉ dùng `id` có trong `candidates` của đúng buổi đó. \
            Mỗi buổi 3–10 bài, không trùng bài trong buổi; hạn chế lặp bài giữa các buổi. \
            Bài `measurement = REPS` trả `repMin`, `repMax`; bài `DURATION` trả `durationSeconds`. \
            Ưu tiên bài có nhóm cơ trong `focusMuscles` và xếp sớm trong buổi, bài phức hợp trước bài đơn khớp. \
            Thời lượng một buổi = 5 phút + tổng của [1 phút + số hiệp × (thời gian thực hiện + nghỉ)], \
            thời gian thực hiện = 4 giây × repMax, nhân đôi nếu `perSide`; không vượt `maxSessionMinutes`. \
            Chỉ trả JSON.""";

    private static final String RETRY_INSTRUCTION =
            " Kết quả lần trước bị loại vì các lỗi trong `previousErrors`, hãy tránh lặp lại.";

    private static final Map<String, Object> INTEGER = Map.of("type", "integer");

    static final Map<String, Object> SCHEMA = object(List.of("sessions"), Map.of(
            "sessions", array(object(List.of("order", "exercises"), Map.of(
                    "order", INTEGER,
                    "exercises", array(object(List.of("exerciseId", "sets", "restSeconds"), Map.of(
                            "exerciseId", INTEGER, "sets", INTEGER, "repMin", INTEGER, "repMax", INTEGER,
                            "durationSeconds", INTEGER, "restSeconds", INTEGER))))))));

    private final GeminiClient gemini;

    GeminiAiPlanAdapter(GeminiClient gemini) {
        this.gemini = gemini;
    }

    @Override
    public List<List<SelectedExercise>> selectExercises(
            ExerciseSelectionRequest request, Names names, List<PlanViolation> previousViolations) {
        String instruction = previousViolations.isEmpty() ? INSTRUCTION : INSTRUCTION + RETRY_INSTRUCTION;
        JsonNode output = gemini.generate(instruction, inputOf(request, names, previousViolations), SCHEMA);
        return selectionOf(output, request.sessions().size());
    }

    @Override
    public Engine engine() {
        return new Engine("GEMINI", gemini.model());
    }

    static String inputOf(ExerciseSelectionRequest request, Names names, List<PlanViolation> previousViolations) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("goal", request.goal());
        input.put("level", request.level());
        input.put("maxSessionMinutes", request.maxSessionMinutes());
        input.put("focusMuscles", sorted(request.focusMuscles()));
        input.put("favoriteExerciseIds", sorted(request.favoriteExerciseIds()));
        input.put("sessions", IntStream.range(0, request.sessions().size())
                .mapToObj(i -> session(i + 1, request.sessions().get(i), names)).toList());
        if (!previousViolations.isEmpty()) {
            input.put("previousErrors", previousViolations.stream().map(GeminiAiPlanAdapter::error).toList());
        }
        return JsonMapper.shared().writeValueAsString(input);
    }

    private static Map<String, Object> session(int order, ExerciseSelectionRequest.Session session, Names names) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("name", names.sessions().get(session.template().code()));
        result.put("muscles", sorted(session.template().muscles()));
        result.put("candidates", session.candidates().stream()
                .map(exercise -> candidate(exercise, names.exercises().get(exercise.id()))).toList());
        return result;
    }

    private static Map<String, Object> candidate(ExerciseFacts exercise, String name) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", exercise.id());
        result.put("name", name);
        result.put("primary", sorted(exercise.primaryMuscles()));
        result.put("mechanic", exercise.mechanic());
        result.put("difficulty", exercise.difficulty());
        result.put("measurement", exercise.measurementType());
        result.put("perSide", exercise.perSide());
        return result;
    }

    private static Map<String, Object> error(PlanViolation violation) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", violation.code());
        if (violation.session() != null) {
            result.put("session", violation.session());
        }
        if (violation.exerciseId() != null) {
            result.put("exerciseId", violation.exerciseId());
        }
        if (violation.muscle() != null) {
            result.put("muscle", violation.muscle());
        }
        return result;
    }

    /** Thiếu, thừa hoặc trùng buổi thì trả rỗng, {@code PlanValidator} báo {@code SESSION_COUNT_MISMATCH}. */
    private static List<List<SelectedExercise>> selectionOf(JsonNode output, int sessionCount) {
        Map<Integer, List<SelectedExercise>> byOrder = new HashMap<>();
        JsonNode sessions = output.path("sessions");
        for (JsonNode session : sessions) {
            Integer order = integer(session.path("order"));
            if (order != null) {
                byOrder.put(order, exercisesOf(session.path("exercises")));
            }
        }
        List<Integer> expected = IntStream.rangeClosed(1, sessionCount).boxed().toList();
        if (sessions.size() != sessionCount || !byOrder.keySet().containsAll(expected)) {
            return List.of();
        }
        return expected.stream().map(byOrder::get).toList();
    }

    private static List<SelectedExercise> exercisesOf(JsonNode exercises) {
        List<SelectedExercise> result = new ArrayList<>();
        for (JsonNode exercise : exercises) {
            Integer id = integer(exercise.path("exerciseId"));
            result.add(new SelectedExercise(
                    // Mã bài bắt đầu từ 1, nên 0 luôn bị PlanValidator loại.
                    id == null ? 0 : id,
                    integer(exercise.path("sets")),
                    integer(exercise.path("repMin")),
                    integer(exercise.path("repMax")),
                    integer(exercise.path("durationSeconds")),
                    integer(exercise.path("restSeconds"))));
        }
        return List.copyOf(result);
    }

    /** {@code null} khi thiếu hoặc không phải số nguyên vừa {@code int}. */
    private static Integer integer(JsonNode node) {
        return node.isIntegralNumber() && node.canConvertToInt() ? node.intValue() : null;
    }

    private static <T extends Comparable<T>> List<T> sorted(Collection<T> values) {
        return values.stream().sorted().toList();
    }

    private static Map<String, Object> object(List<String> required, Map<String, Object> properties) {
        return Map.of("type", "object", "required", required, "properties", properties);
    }

    private static Map<String, Object> array(Map<String, Object> items) {
        return Map.of("type", "array", "items", items);
    }
}

package com.gym.plan.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.exercise.MeasurementType;
import com.gym.exercise.Mechanic;
import com.gym.plan.domain.AiPlanPort.Names;
import com.gym.plan.domain.AiUnavailableException;
import com.gym.plan.domain.ExerciseFacts;
import com.gym.plan.domain.ExerciseSelectionRequest;
import com.gym.plan.domain.PlanViolation;
import com.gym.plan.domain.PlanViolation.Code;
import com.gym.plan.domain.SelectedExercise;
import com.gym.plan.domain.SplitCatalog;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Bắt nguyên nội dung gửi đi ở một máy chủ giả, nên thấy đúng những gì Google sẽ nhận. */
@Timeout(30)
class GeminiAiPlanAdapterTests {

    private static final ExerciseFacts SQUAT = new ExerciseFacts(3, ExerciseCategory.STRENGTH, Mechanic.COMPOUND,
            Level.BEGINNER, ImpactLevel.MODERATE, MeasurementType.REPS, false, Set.of("QUADS", "GLUTES"),
            Set.of("HAMSTRINGS"), Set.of(BodyRegion.KNEE), true);
    private static final ExerciseFacts ROPE = new ExerciseFacts(63, ExerciseCategory.HYBRID, null,
            Level.BEGINNER, ImpactLevel.LOW, MeasurementType.DURATION, true, Set.of("SHOULDERS"),
            Set.of(), Set.of(BodyRegion.SHOULDER), true);

    private static final ExerciseSelectionRequest REQUEST = new ExerciseSelectionRequest(
            "FAT_LOSS", Level.BEGINNER,
            List.of(session("FB_A", Set.of("QUADS", "GLUTES", "BACK"), SQUAT, ROPE),
                    session("FB_B", Set.of("SHOULDERS"), ROPE)),
            List.of("GLUTES"), Set.of(12L, 3L), 45);
    private static final Names NAMES = new Names(
            Map.of("FB_A", "Toàn thân A", "FB_B", "Toàn thân B"), Map.of(3L, "Goblet Squat", 63L, "Battle Rope Wave"));

    private HttpServer server;
    private String output;
    private JsonNode sent;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            sent = JsonMapper.shared().readTree(exchange.getRequestBody().readAllBytes());
            byte[] reply = JsonMapper.shared().writeValueAsString(Map.of("steps", List.of(Map.of(
                    "type", "model_output", "content", List.of(Map.of("type", "text", "text", output))))))
                    .getBytes(StandardCharsets.UTF_8);
            try (exchange) {
                exchange.sendResponseHeaders(200, reply.length);
                exchange.getResponseBody().write(reply);
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void guiDungMauVaDocLaiTheoThuTuBuoi() {
        output = """
                {"sessions": [
                  {"order": 2, "exercises": [
                    {"exerciseId": 63, "sets": 3, "durationSeconds": 30, "restSeconds": 45}]},
                  {"order": 1, "exercises": [
                    {"exerciseId": 3, "sets": 3, "repMin": 8, "repMax": 12, "restSeconds": 60},
                    {"exerciseId": 63, "sets": 2, "durationSeconds": 20, "restSeconds": 30}]}]}""";

        assertThat(select(List.of())).containsExactly(
                List.of(new SelectedExercise(3, 3, 8, 12, null, 60), new SelectedExercise(63, 2, null, null, 20, 30)),
                List.of(new SelectedExercise(63, 3, null, null, 30, 45)));

        assertThat(input()).isEqualTo(JsonMapper.shared().readTree("""
                {"goal": "FAT_LOSS", "level": "BEGINNER", "maxSessionMinutes": 45,
                 "focusMuscles": ["GLUTES"], "favoriteExerciseIds": [3, 12],
                 "sessions": [
                   {"order": 1, "name": "Toàn thân A", "muscles": ["BACK", "GLUTES", "QUADS"], "candidates": [
                     {"id": 3, "name": "Goblet Squat", "primary": ["GLUTES", "QUADS"], "mechanic": "COMPOUND",
                      "difficulty": "BEGINNER", "measurement": "REPS", "perSide": false},
                     {"id": 63, "name": "Battle Rope Wave", "primary": ["SHOULDERS"], "mechanic": null,
                      "difficulty": "BEGINNER", "measurement": "DURATION", "perSide": true}]},
                   {"order": 2, "name": "Toàn thân B", "muscles": ["SHOULDERS"], "candidates": [
                     {"id": 63, "name": "Battle Rope Wave", "primary": ["SHOULDERS"], "mechanic": null,
                      "difficulty": "BEGINNER", "measurement": "DURATION", "perSide": true}]}]}"""));
        assertThat(sent.path("system_instruction").asString()).doesNotContain("previousErrors");
    }

    /** Quy tắc 12: thêm trường mới vào yêu cầu thì phải sửa 05 mục 7.3 trước, rồi mới sửa danh sách này. */
    @Test
    void chiGuiCacTruongDuocPhep() {
        output = "{\"sessions\": []}";
        select(List.of(new PlanViolation(Code.EXERCISE_NOT_ALLOWED, 1, 99L, null)));

        assertThat(fieldsOf(input(), new TreeSet<>())).containsExactlyInAnyOrder(
                "goal", "level", "maxSessionMinutes", "focusMuscles", "favoriteExerciseIds", "sessions",
                "order", "name", "muscles", "candidates",
                "id", "primary", "mechanic", "difficulty", "measurement", "perSide",
                "previousErrors", "code", "session", "exerciseId");
        // Chống chỉ định và mức va đập của bài làm lộ chấn thương, chỉ số cơ thể.
        assertThat(sent.toString()).doesNotContain("KNEE", "MODERATE", "HAMSTRINGS");
    }

    @Test
    void lanGoiLaiKemLoiLanTruoc() {
        output = "{\"sessions\": []}";
        select(List.of(new PlanViolation(Code.DURATION_EXCEEDED, 2, null, null),
                new PlanViolation(Code.EXERCISE_NOT_ALLOWED, 1, 99L, null),
                new PlanViolation(Code.FOCUS_NOT_COVERED, null, null, "GLUTES")));

        assertThat(input().path("previousErrors")).isEqualTo(JsonMapper.shared().readTree("""
                [{"code": "DURATION_EXCEEDED", "session": 2},
                 {"code": "EXERCISE_NOT_ALLOWED", "session": 1, "exerciseId": 99},
                 {"code": "FOCUS_NOT_COVERED", "muscle": "GLUTES"}]"""));
        assertThat(sent.path("system_instruction").asString()).contains("previousErrors");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{}", "{\"sessions\": 5}", "{\"sessions\": []}",
        "{\"sessions\": [{\"order\": 1, \"exercises\": []}]}",
        "{\"sessions\": [{\"order\": 1, \"exercises\": []}, {\"order\": 1, \"exercises\": []}]}",
        "{\"sessions\": [{\"order\": 0, \"exercises\": []}, {\"order\": 1, \"exercises\": []}]}",
        "{\"sessions\": [{\"exercises\": []}, {\"order\": 2, \"exercises\": []}]}",
        "{\"sessions\": [{\"order\": 1, \"exercises\": []}, {\"order\": 2, \"exercises\": []},"
                + " {\"order\": 2, \"exercises\": []}]}"
    })
    void cacBuoiKhongKhopThiTraRong(String reply) {
        output = reply;
        assertThat(select(List.of())).isEmpty();
    }

    @Test
    void truongHongThanhRongDeBoKiemTraBat() {
        output = """
                {"sessions": [{"order": 1, "exercises": [
                    {"exerciseId": "ba", "sets": 2.5, "repMin": null, "repMax": 99999999999, "restSeconds": "60"}]},
                  {"order": 2}]}""";
        assertThat(select(List.of())).containsExactly(
                List.of(new SelectedExercise(0, null, null, null, null, null)), List.of());
    }

    @Test
    void khongPhaiJsonThiBaoKhongDungDuoc() {
        output = "Xin lỗi";
        assertThatExceptionOfType(AiUnavailableException.class).isThrownBy(() -> select(List.of()));
    }

    private List<List<SelectedExercise>> select(List<PlanViolation> previous) {
        GeminiClient client = new GeminiClient("http://127.0.0.1:" + server.getAddress().getPort(), "khoa", "mo-hinh",
                Duration.ofSeconds(5), () -> Duration.ZERO);
        return new GeminiAiPlanAdapter(client).selectExercises(REQUEST, NAMES, previous);
    }

    private JsonNode input() {
        return JsonMapper.shared().readTree(sent.path("input").asString());
    }

    private static Set<String> fieldsOf(JsonNode node, Set<String> found) {
        node.propertyNames().forEach(found::add);
        node.forEach(child -> fieldsOf(child, found));
        return found;
    }

    private static ExerciseSelectionRequest.Session session(
            String code, Set<String> muscles, ExerciseFacts... candidates) {
        return new ExerciseSelectionRequest.Session(
                new SplitCatalog.Template(code, ExerciseCategory.STRENGTH, muscles), List.of(candidates));
    }
}

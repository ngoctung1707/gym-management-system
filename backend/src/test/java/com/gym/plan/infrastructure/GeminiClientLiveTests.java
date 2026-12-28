package com.gym.plan.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.LiveReport;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Gọi Gemini thật với dữ liệu mẫu và đúng schema ở 05 mục 7.3. */
@Tag("live")
class GeminiClientLiveTests {

    private static final Map<String, Object> INTEGER = Map.of("type", "integer");

    private static final Map<String, Object> SCHEMA = object(List.of("sessions"), Map.of(
            "sessions", array(object(List.of("order", "exercises"), Map.of(
                    "order", INTEGER,
                    "exercises", array(object(List.of("exerciseId", "sets", "restSeconds"), Map.of(
                            "exerciseId", INTEGER, "sets", INTEGER, "repMin", INTEGER, "repMax", INTEGER,
                            "durationSeconds", INTEGER, "restSeconds", INTEGER))))))));

    private static final String INPUT = """
            {"goal": "FAT_LOSS", "level": "BEGINNER", "maxSessionMinutes": 45, "focusMuscles": ["GLUTES"],
             "favoriteExerciseIds": [12],
             "sessions": [{"order": 1, "name": "Toàn thân A", "muscles": ["CHEST", "BACK", "QUADS"], "candidates": [
               {"id": 3, "name": "Goblet Squat", "primary": ["QUADS", "GLUTES"], "mechanic": "COMPOUND",
                "difficulty": "BEGINNER", "measurement": "REPS", "perSide": false},
               {"id": 12, "name": "Push-up", "primary": ["CHEST"], "mechanic": "COMPOUND",
                "difficulty": "BEGINNER", "measurement": "REPS", "perSide": false},
               {"id": 20, "name": "Seated Cable Row", "primary": ["BACK"], "mechanic": "COMPOUND",
                "difficulty": "BEGINNER", "measurement": "REPS", "perSide": false},
               {"id": 31, "name": "Plank", "primary": ["ABS"], "mechanic": "ISOLATION",
                "difficulty": "BEGINNER", "measurement": "DURATION", "perSide": false}]}]}""";

    @Test
    void traJsonDungSchema() throws Exception {
        GeminiClient client = new GeminiClient(
                "https://generativelanguage.googleapis.com",
                LiveReport.env("GEMINI_API_KEY"), LiveReport.env("GEMINI_MODEL"));

        LiveReport.measure("GEMINI", () -> {
            JsonNode result = client.generate(
                    "Chọn 3 đến 4 bài cho mỗi buổi, chỉ dùng id có trong candidates của buổi đó. Bài REPS trả repMin, "
                            + "repMax; bài DURATION trả durationSeconds. Chỉ trả JSON.",
                    INPUT, SCHEMA);
            assertThat(result.path("sessions").size()).as("so buoi").isEqualTo(1);
            JsonNode exercises = result.path("sessions").get(0).path("exercises");
            assertThat(exercises.size()).as("so bai").isBetween(3, 4);
            for (JsonNode exercise : exercises) {
                assertThat(exercise.path("exerciseId").asInt(0)).as("ma bai").isIn(3, 12, 20, 31);
                assertThat(exercise.path("sets").isInt()).as("sets la so nguyen").isTrue();
                assertThat(exercise.path("restSeconds").isInt()).as("restSeconds la so nguyen").isTrue();
            }
            return null;
        });
    }

    private static Map<String, Object> object(List<String> required, Map<String, Object> properties) {
        return Map.of("type", "object", "required", required, "properties", properties);
    }

    private static Map<String, Object> array(Map<String, Object> items) {
        return Map.of("type", "array", "items", items);
    }
}

package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.exercise.MeasurementType;
import com.gym.exercise.Mechanic;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.junit.jupiter.params.provider.Arguments;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Đọc ca kiểm thử, danh mục bài tập (JSON) và danh mục kiểu lịch từ chính {@code V3__seed_catalog.sql}. */
public final class AlgorithmCases {

    static final JsonMapper JSON = JsonMapper.builder().build();
    public static final Map<Level, Integer> MAX_SESSIONS =
            Map.of(Level.BEGINNER, 4, Level.INTERMEDIATE, 5, Level.ADVANCED, 6);

    private static final Path CASES = Path.of("src/test/resources/ca-kiem-thu");
    private static final String SEED = text(Path.of("src/main/resources/db/migration/V3__seed_catalog.sql"));
    private static final JsonNode EXERCISES = JSON.readTree(text(CASES.resolve("bai-tap.json")));

    private AlgorithmCases() {
    }

    /** Mỗi ca gồm tên, {@code dauVao}, {@code ketQua}. */
    static Stream<Arguments> of(String file, String group) {
        return stream(JSON.readTree(text(CASES.resolve(file))).get(group))
                .map(testCase -> Arguments.of(
                        testCase.get("ten").asString(), testCase.get("dauVao"), testCase.get("ketQua")));
    }

    static List<ExerciseFacts> exercises() {
        return stream(EXERCISES).map(AlgorithmCases::exercise).toList();
    }

    public static Map<Long, ExerciseFacts> exercisesById() {
        return exercises().stream().collect(Collectors.toMap(ExerciseFacts::id, Function.identity()));
    }

    /** Trong ca kiểm thử, bài tập được gọi bằng tên tiếng Anh; số là mã bài không có thật. */
    static long idOf(JsonNode nameOrId) {
        return nameOrId.isNumber() ? nameOrId.asLong() : idOf(nameOrId.asString());
    }

    static long idOf(String name) {
        return stream(EXERCISES)
                .filter(node -> node.get("name").asString().equals(name))
                .findFirst().orElseThrow(() -> new AssertionError("Không có bài " + name))
                .get("id").asLong();
    }

    public static String nameOf(long id) {
        return stream(EXERCISES).filter(node -> node.get("id").asLong() == id)
                .findFirst().orElseThrow().get("name").asString();
    }

    private static ExerciseFacts exercise(JsonNode node) {
        JsonNode mechanic = node.get("mechanic");
        return new ExerciseFacts(
                node.get("id").asLong(),
                ExerciseCategory.valueOf(node.get("category").asString()),
                mechanic == null || mechanic.isNull() ? null : Mechanic.valueOf(mechanic.asString()),
                Level.valueOf(node.get("difficulty").asString()),
                ImpactLevel.valueOf(node.get("impact").asString()),
                MeasurementType.valueOf(node.get("measurement").asString()),
                node.get("perSide").asBoolean(),
                Set.copyOf(strings(node.get("primary"))),
                Set.copyOf(strings(node.get("secondary"))),
                regions(node.get("contra")),
                node.get("status").asString().equals("PUBLISHED"));
    }

    static List<String> strings(JsonNode array) {
        return stream(array).map(JsonNode::asString).toList();
    }

    static Set<BodyRegion> regions(JsonNode array) {
        return stream(array).map(node -> BodyRegion.valueOf(node.asString())).collect(Collectors.toSet());
    }

    static Stream<JsonNode> stream(JsonNode array) {
        return StreamSupport.stream(array.spliterator(), false);
    }

    /** Danh mục khởi tạo. Biểu thức không khớp đủ dòng thì hỏng ngay, không âm thầm thiếu. */
    public static SplitCatalog seedCatalog() {
        Map<String, List<SplitCatalog.Template>> templates = new LinkedHashMap<>();
        Map<String, Set<String>> muscles = rows("\\('(\\w+)', (\\d), '\\{([A-Z,]+)}'\\)")
                .collect(Collectors.toMap(row -> row.group(1) + row.group(2),
                        row -> Set.of(row.group(3).split(","))));
        rows("\\('(\\w+)', (\\d), '(\\w+)', '[^']*', '(STRENGTH|CARDIO|HYBRID|RECOVERY)'\\)").forEach(row ->
                templates.computeIfAbsent(row.group(1), code -> new ArrayList<>()).add(new SplitCatalog.Template(
                        row.group(3), ExerciseCategory.valueOf(row.group(4)),
                        muscles.get(row.group(1) + row.group(2)))));

        List<SplitCatalog.Split> splits =
                rows("\\('(\\w+)', '[^']*', '[^']*', '\\{([\\d,]+)}', '(\\w+)', '(\\w+)'\\)")
                        .map(row -> new SplitCatalog.Split(
                                row.group(1),
                                Arrays.stream(row.group(2).split(",")).map(Integer::valueOf)
                                        .collect(Collectors.toSet()),
                                Level.valueOf(row.group(3)), Level.valueOf(row.group(4)),
                                templates.get(row.group(1))))
                        .toList();

        String goalSplits = SEED.substring(SEED.indexOf("INSERT INTO goal_split"));
        Map<String, Map<String, Integer>> priorities = new LinkedHashMap<>();
        rows(goalSplits, "\\('([A-Z_]+)', '([A-Z_]+)', (\\d)\\)").forEach(row -> priorities
                .computeIfAbsent(row.group(1), code -> new LinkedHashMap<>())
                .put(row.group(2), Integer.valueOf(row.group(3))));
        List<SplitCatalog.Goal> goals = rows("\\('([A-Z_]+)', '[^']*', '[^']*', (true|false), ")
                .map(row -> new SplitCatalog.Goal(row.group(1), Boolean.parseBoolean(row.group(2)),
                        priorities.getOrDefault(row.group(1), Map.of())))
                .toList();

        assertThat(goals).hasSize(8);
        assertThat(splits).hasSize(7);
        assertThat(templates.values().stream().mapToInt(List::size).sum()).isEqualTo(23);
        assertThat(priorities.values().stream().mapToInt(Map::size).sum()).isEqualTo(20);
        return new SplitCatalog(goals, splits);
    }

    /** Tên tiếng Việt của buổi mẫu; mã trùng ở hai kiểu lịch thì cùng tên. */
    public static String templateNameOf(String code) {
        return rows("\\('\\w+', \\d, '" + code + "', '([^']*)', '(?:STRENGTH|CARDIO|HYBRID|RECOVERY)'\\)")
                .findFirst().orElseThrow(() -> new AssertionError("Không có buổi mẫu " + code)).group(1);
    }

    static Set<String> seedMuscleGroups() {
        int start = SEED.indexOf("INSERT INTO muscle_group");
        return rows(SEED.substring(start, SEED.indexOf(';', start)), "\\('([A-Z_]+)', '[^']*', \\d+\\)")
                .map(row -> row.group(1)).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static Stream<MatchResult> rows(String regex) {
        return rows(SEED, regex);
    }

    private static Stream<MatchResult> rows(String sql, String regex) {
        return Pattern.compile(regex).matcher(sql).results();
    }

    private static String text(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

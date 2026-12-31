package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.Level;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;

@Tag("algorithm")
class SplitSchedulingServiceTests {

    private static final SplitCatalog CATALOG = AlgorithmCases.seedCatalog();

    private final SplitSchedulingService service =
            new SplitSchedulingService(CATALOG, AlgorithmCases.MAX_SESSIONS);

    static Stream<Arguments> cases() {
        return AlgorithmCases.of("01-chon-kieu-lich.json", "determineSplitOptions");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void quaHetCaKiemThu(String name, JsonNode input, JsonNode expected) {
        Map<Level, Integer> maxSessions = Stream.of(Level.values()).collect(Collectors.toMap(
                level -> level, level -> input.get("maxSessionsByLevel").get(level.name()).asInt()));

        SplitOptions result = new SplitSchedulingService(CATALOG, maxSessions).determineSplitOptions(
                input.get("goal").asString(), Level.valueOf(input.get("level").asString()),
                AlgorithmCases.stream(input.get("availableDays")).map(JsonNode::asInt).collect(Collectors.toSet()),
                input.has("capOverride") ? input.get("capOverride").asInt() : null);

        assertThat(AlgorithmCases.JSON.<JsonNode>valueToTree(toMap(result))).isEqualTo(expected);
    }

    @Test
    void duChinCa() {
        assertThat(cases()).hasSize(9);
    }

    /** BR-26(1): mọi mục tiêu không cần PT × trình độ × tập ngày rảnh đều ra lịch, và lịch nào cũng đúng BR-22. */
    @Test
    void moiToHopDeuCoLichDungQuyTac() {
        int count = 0;
        for (SplitCatalog.Goal goal : CATALOG.goals()) {
            if (goal.requiresTrainer()) {
                continue;
            }
            for (Level level : Level.values()) {
                for (int mask = 1; mask < 128; mask++) {
                    Set<Integer> days = daysOf(mask);
                    SplitOptions result = service.determineSplitOptions(goal.code(), level, days, null);
                    count++;
                    assertThat(result.options()).isNotEmpty();
                    assertThat(result.options().stream().filter(SplitOption::recommended)).hasSize(1);
                    assertThat(result.options().getFirst().recommended()).isTrue();
                    for (SplitOption option : result.options()) {
                        List<PlacedSession> sessions = option.sessions();
                        assertThat(sessions).hasSize(result.sessionCount())
                                .hasSizeLessThanOrEqualTo(AlgorithmCases.MAX_SESSIONS.get(level));
                        assertThat(sessions).allMatch(session -> days.contains(session.dayOfWeek()));
                        assertThat(option.split().fits(level)).isTrue();
                        assertRecovery(sessions);
                    }
                }
            }
        }
        assertThat(count).isEqualTo(2667);
    }

    /** Chủ nhật và thứ Hai liền kề: hai buổi chung nhóm cơ không xếp được, khác nhóm cơ thì được. */
    @Test
    void chuNhatLienKeThuHai() {
        assertThat(service.arrangeSessions(CATALOG.split("FULL_BODY"), 2, Set.of(1, 7))).isEmpty();
        assertThat(service.arrangeSessions(CATALOG.split("UPPER_LOWER"), 2, Set.of(1, 7))).isPresent();
    }

    @Test
    void soNgayRanhItHonSoBuoiThiKhongXepDuoc() {
        assertThat(service.arrangeSessions(CATALOG.split("FULL_BODY"), 3, Set.of(1, 3))).isEmpty();
    }

    @Test
    void danhMucKhongXepDuocThiBaoLoi() {
        SplitCatalog onlyTwoSessions = new SplitCatalog(
                List.of(new SplitCatalog.Goal("X", false, Map.of("S", 1))),
                List.of(new SplitCatalog.Split("S", Set.of(2), Level.BEGINNER, Level.ADVANCED,
                        List.of(new SplitCatalog.Template("A", ExerciseCategory.STRENGTH, Set.of("CHEST"))))));
        SplitSchedulingService broken = new SplitSchedulingService(onlyTwoSessions, AlgorithmCases.MAX_SESSIONS);

        assertThatThrownBy(() -> broken.determineSplitOptions("X", Level.BEGINNER, Set.of(3), null))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("X");
    }

    static Set<Integer> daysOf(int mask) {
        return IntStream.rangeClosed(1, 7).filter(day -> (mask >> (day - 1) & 1) == 1)
                .boxed().collect(Collectors.toSet());
    }

    private static void assertRecovery(List<PlacedSession> sessions) {
        for (PlacedSession a : sessions) {
            for (PlacedSession b : sessions) {
                if (a.dayOfWeek() % 7 + 1 == b.dayOfWeek()) {
                    assertThat(Collections.disjoint(a.template().muscles(), b.template().muscles()))
                            .as("%s và %s", a, b).isTrue();
                }
            }
        }
    }

    private static Map<String, Object> toMap(SplitOptions result) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("requiresTrainer", result.requiresTrainer());
        map.put("sessionCount", result.sessionCount());
        map.put("options", result.options().stream().map(option -> Map.of(
                "split", option.split().code(),
                "recommended", option.recommended(),
                "days", option.sessions().stream().map(PlacedSession::dayOfWeek).toList(),
                "sessions", option.sessions().stream().map(session -> session.template().code()).toList()))
                .toList());
        return map;
    }
}

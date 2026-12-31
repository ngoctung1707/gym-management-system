package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;

@Tag("algorithm")
class SubstituteFinderTests {

    private static final List<ExerciseFacts> EXERCISES = AlgorithmCases.exercises();
    private static final Map<Long, ExerciseFacts> BY_ID = AlgorithmCases.exercisesById();

    static Stream<Arguments> cases() {
        return AlgorithmCases.of("05-chon-bai.json", "substitutes");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void quaHetCaKiemThu(String name, JsonNode input, JsonNode expected) {
        assertThat(find(input, EXERCISES)).extracting(exercise -> AlgorithmCases.nameOf(exercise.id()))
                .containsExactlyElementsOf(AlgorithmCases.strings(expected));
        assertThat(find(input, EXERCISES.reversed())).isEqualTo(find(input, EXERCISES));
    }

    @Test
    void duBonCa() {
        assertThat(cases()).hasSize(4);
    }

    /** Bài mới kế thừa số hiệp, số lần của bài gốc nên phải cùng cách ghi kết quả. */
    @Test
    void moiBaiThayTheCungCachGhiKetQuaVaChungCoChinh() {
        CandidateFilter filter = new CandidateFilter(Set.of(), ImpactLevel.HIGH);
        for (ExerciseFacts original : EXERCISES) {
            assertThat(SubstituteFinder.find(
                    original, EXERCISES, Set.of(), filter, Level.BEGINNER, Set.of(), Set.of()))
                    .doesNotContain(original)
                    .allMatch(exercise -> exercise.measurementType() == original.measurementType())
                    .allMatch(exercise -> exercise.primaryMuscles().stream()
                            .anyMatch(original.primaryMuscles()::contains));
        }
    }

    private static List<ExerciseFacts> find(JsonNode input, List<ExerciseFacts> exercises) {
        return SubstituteFinder.find(
                BY_ID.get(AlgorithmCases.idOf(input.get("original"))), exercises, ids(input.get("inSession")),
                new CandidateFilter(AlgorithmCases.regions(input.get("injuredRegions")),
                        ImpactLevel.valueOf(input.get("maxImpactLevel").asString())),
                Level.valueOf(input.get("level").asString()),
                ids(input.get("favorites")), ids(input.get("trainedBefore")));
    }

    private static Set<Long> ids(JsonNode names) {
        return AlgorithmCases.stream(names).map(AlgorithmCases::idOf).collect(Collectors.toSet());
    }
}

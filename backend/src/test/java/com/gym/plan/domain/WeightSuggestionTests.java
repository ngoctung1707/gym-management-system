package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;

@Tag("algorithm")
class WeightSuggestionTests {

    static Stream<Arguments> cases() {
        return AlgorithmCases.of("05-chon-bai.json", "suggestWeight");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void quaHetCaKiemThu(String name, JsonNode input, JsonNode expected) {
        List<WeightSuggestion.PerformedSet> sets = AlgorithmCases.stream(input.get("sets"))
                .map(set -> new WeightSuggestion.PerformedSet(
                        set.get("weightKg").isNull() ? null : set.get("weightKg").decimalValue(),
                        set.get("reps").asInt()))
                .toList();

        assertSuggestion(sets, input.get("repMax").asInt(), expected.isNull() ? null : expected.decimalValue());
    }

    @Test
    void duNamCa() {
        assertThat(cases()).hasSize(5);
    }

    /** 125 × 1,02 = 127,5 đúng bội số nên giữ nguyên, không nhảy thêm một nấc. */
    @ParameterizedTest
    @CsvSource({"125, 127.5", "122.5, 125", "2.5, 5", "7.25, 7.5", "125.01, 130"})
    void lamTronLenBoiSoHaiPhayNam(BigDecimal weight, BigDecimal expected) {
        assertSuggestion(List.of(new WeightSuggestion.PerformedSet(weight, 11)), 10, expected);
    }

    @Test
    void khongDuDuLieuThiKhongGoiY() {
        assertSuggestion(List.of(), 10, null);
        assertSuggestion(List.of(new WeightSuggestion.PerformedSet(BigDecimal.ZERO, 12)), 10, null);
        assertSuggestion(List.of(new WeightSuggestion.PerformedSet(new BigDecimal("40"), 12),
                new WeightSuggestion.PerformedSet(null, 12)), 10, null);
    }

    private static void assertSuggestion(
            List<WeightSuggestion.PerformedSet> sets, int repMax, BigDecimal expected) {
        if (expected == null) {
            assertThat(WeightSuggestion.suggest(sets, repMax)).isEmpty();
        } else {
            assertThat(WeightSuggestion.suggest(sets, repMax)).get()
                    .satisfies(value -> assertThat(value).isEqualByComparingTo(expected));
        }
    }
}

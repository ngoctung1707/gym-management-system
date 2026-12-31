package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.exercise.Level;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;

@Tag("algorithm")
class SplitCatalogValidatorTests {

    private static final SplitCatalog SEED = AlgorithmCases.seedCatalog();

    static Stream<Arguments> cases() {
        return AlgorithmCases.of("01-chon-kieu-lich.json", "validateCatalog");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void quaHetCaKiemThu(String name, JsonNode input, JsonNode expected) {
        SplitCatalog catalog = input.has("thayDoi") ? changed(input.get("thayDoi").asString()) : SEED;

        assertThat(SplitCatalogValidator.validate(catalog)).extracting(SplitCatalogValidatorTests::format)
                .containsExactlyElementsOf(AlgorithmCases.strings(expected));
    }

    @Test
    void duBaCa() {
        assertThat(cases()).hasSize(3);
    }

    @Test
    void haiKieuLichCungThuTuUuTien() {
        SplitCatalog catalog = withGoal(
                new SplitCatalog.Goal("FAT_LOSS", false, Map.of("FULL_BODY", 1, "HYBRID", 1)));

        assertThat(SplitCatalogValidator.validate(catalog)).extracting(SplitCatalogValidatorTests::format)
                .containsExactly("DUPLICATE_PRIORITY:FAT_LOSS");
    }

    /** Kiểu lịch 1 buổi nhưng không dành cho mọi trình độ thì chưa đủ làm phương án cuối. */
    @Test
    void kieuLichMotBuoiPhaiDanhChoMoiTrinhDo() {
        SplitCatalog.Split fullBody = SEED.split("FULL_BODY");
        SplitCatalog catalog = withSplit(new SplitCatalog.Split("FULL_BODY", fullBody.sessionCounts(),
                Level.BEGINNER, Level.INTERMEDIATE, fullBody.templates()));

        assertThat(SplitCatalogValidator.validate(catalog)).extracting(SplitCatalogValidatorTests::format)
                .contains("GOAL_WITHOUT_FALLBACK_SPLIT:FAT_LOSS")
                .doesNotContain("GOAL_WITHOUT_FALLBACK_SPLIT:MAINTENANCE", "GOAL_WITHOUT_FALLBACK_SPLIT:COMPETITION");
    }

    private static SplitCatalog changed(String change) {
        return switch (change) {
            case "HYBRID.allowedSessionCounts = [2,3,4]" -> {
                SplitCatalog.Split hybrid = SEED.split("HYBRID");
                yield withSplit(new SplitCatalog.Split("HYBRID", Set.of(2, 3, 4),
                        hybrid.minLevel(), hybrid.maxLevel(), hybrid.templates()));
            }
            case "MAINTENANCE chỉ còn UPPER_LOWER" ->
                    withGoal(new SplitCatalog.Goal("MAINTENANCE", false, Map.of("UPPER_LOWER", 2)));
            default -> throw new AssertionError("Chưa hiểu thay đổi: " + change);
        };
    }

    private static SplitCatalog withSplit(SplitCatalog.Split changed) {
        List<SplitCatalog.Split> splits = SEED.splits().stream()
                .map(split -> split.code().equals(changed.code()) ? changed : split).toList();
        return new SplitCatalog(SEED.goals(), splits);
    }

    private static SplitCatalog withGoal(SplitCatalog.Goal changed) {
        List<SplitCatalog.Goal> goals = SEED.goals().stream()
                .map(goal -> goal.code().equals(changed.code()) ? changed : goal).toList();
        return new SplitCatalog(goals, SEED.splits());
    }

    private static String format(CatalogViolation violation) {
        return violation.code() + ":" + violation.subject()
                + (violation.sessionCount() == null ? "" : ":" + violation.sessionCount());
    }
}

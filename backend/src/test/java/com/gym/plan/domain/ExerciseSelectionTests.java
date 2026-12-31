package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.exercise.MeasurementType;
import com.gym.exercise.Mechanic;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;

/** Lọc ứng viên, ước lượng thời lượng, kiểm tra đầu ra và bộ quy tắc dự phòng (05 mục 7). */
@Tag("algorithm")
class ExerciseSelectionTests {

    private static final SplitCatalog CATALOG = AlgorithmCases.seedCatalog();
    private static final List<ExerciseFacts> EXERCISES = AlgorithmCases.exercises();
    private static final Map<Long, ExerciseFacts> BY_ID = AlgorithmCases.exercisesById();

    static Stream<Arguments> estimateCases() {
        return AlgorithmCases.of("05-chon-bai.json", "estimateMinutes");
    }

    static Stream<Arguments> validateCases() {
        return AlgorithmCases.of("05-chon-bai.json", "validate");
    }

    static Stream<Arguments> ruleCases() {
        return AlgorithmCases.of("05-chon-bai.json", "ruleSelect");
    }

    @Test
    void duSoCa() {
        assertThat(estimateCases()).hasSize(1);
        assertThat(validateCases()).hasSize(11);
        assertThat(ruleCases()).hasSize(5);
    }

    // ---------------------------------------------------------------- thời lượng

    @ParameterizedTest(name = "{0}")
    @MethodSource("estimateCases")
    void uocLuongThoiLuong(String name, JsonNode input, JsonNode expected) {
        Map<Long, ExerciseFacts> facts = new HashMap<>();
        input.get("items").forEach(item -> facts.put(item.get("exerciseId").asLong(), facts(
                item.get("exerciseId").asLong(), MeasurementType.REPS, item.get("perSide").asBoolean(), "QUADS")));
        List<SelectedExercise> items =
                AlgorithmCases.stream(input.get("items")).map(ExerciseSelectionTests::item).toList();

        assertThat(SessionDurationEstimator.estimateMinutes(items, facts)).isEqualTo(expected.asInt());
    }

    /** 300 + 60 + 1 × (thời gian + 0) giây; đúng nửa phút thì làm tròn lên. */
    @ParameterizedTest
    @CsvSource({"29, false, 6", "30, false, 7", "15, true, 7", "14, true, 6"})
    void lamTronNuaLenVaNhanDoiBaiTapTungBen(int seconds, boolean perSide, int minutes) {
        SelectedExercise item = new SelectedExercise(1, 1, null, null, seconds, 0);

        assertThat(SessionDurationEstimator.estimateMinutes(
                List.of(item), Map.of(1L, facts(1, MeasurementType.DURATION, perSide, "CORE")))).isEqualTo(minutes);
    }

    // ---------------------------------------------------------------- lọc ứng viên

    @Test
    void nguoiMoiKhongNhanBaiNangCao() {
        SplitCatalog.Template upper = CATALOG.split("UPPER_LOWER").templates().getFirst();
        CandidateFilter filter = new CandidateFilter(Set.of(), ImpactLevel.HIGH);

        assertThat(filter.forSession(upper, Level.BEGINNER, EXERCISES))
                .noneMatch(exercise -> exercise.difficulty() == Level.ADVANCED);
        assertThat(filter.forSession(CATALOG.split("PPL").templates().getLast(), Level.INTERMEDIATE, EXERCISES))
                .anyMatch(exercise -> exercise.difficulty() == Level.ADVANCED);
    }

    @Test
    void locTheoAnToanLoaiBuoiVaNhomCo() {
        CandidateFilter filter = new CandidateFilter(Set.of(BodyRegion.KNEE), ImpactLevel.LOW);
        for (SplitCatalog.Split split : CATALOG.splits()) {
            for (SplitCatalog.Template template : split.templates()) {
                assertThat(filter.forSession(template, Level.ADVANCED, EXERCISES)).isNotEmpty()
                        .allMatch(exercise -> !exercise.contraindications().contains(BodyRegion.KNEE))
                        .allMatch(exercise -> exercise.impactLevel() == ImpactLevel.LOW)
                        .allMatch(exercise -> template.muscles().containsAll(exercise.primaryMuscles()))
                        .allMatch(exercise -> (exercise.category() == ExerciseCategory.RECOVERY)
                                == (template.category() == ExerciseCategory.RECOVERY));
            }
        }
    }

    /** Bài đã ẩn, hoặc có thiết bị đã gỡ khỏi danh mục (BR-11). */
    @Test
    void boBaiKhongDungDuoc() {
        ExerciseFacts hidden = new ExerciseFacts(1, ExerciseCategory.STRENGTH, Mechanic.COMPOUND, Level.BEGINNER,
                ImpactLevel.LOW, MeasurementType.REPS, false, Set.of("CHEST"), Set.of(), Set.of(), false);

        assertThat(new CandidateFilter(Set.of(), ImpactLevel.HIGH).isAllowed(hidden)).isFalse();
    }

    // ---------------------------------------------------------------- kiểm tra đầu ra

    @ParameterizedTest(name = "{0}")
    @MethodSource("validateCases")
    void kiemTraDauRa(String name, JsonNode input, JsonNode expected) {
        List<List<SelectedExercise>> selection = AlgorithmCases.stream(input.get("selection"))
                .map(session -> AlgorithmCases.stream(session).map(ExerciseSelectionTests::item).toList())
                .toList();

        List<PlanViolation> violations = PlanValidator.validate(selection, request(input), BY_ID);

        assertThat(violations).extracting(violation -> violation.code().name())
                .containsExactlyElementsOf(AlgorithmCases.strings(expected));
    }

    /** Như {@code ck_plan_exercise_target}: bài tính giờ thừa một trường số lần cũng không lưu được. */
    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
        "3, -, -, 20, 45, true",
        "3, 8, -, 20, 45, false",
        "3, -, 12, 20, 45, false",
        "3, 8, 12, 20, 45, false",
        "3, 8, 12, -, 45, false",
        "3, -, -, 5, 45, true",
        "3, -, -, 4, 45, false",
        "1, -, -, 7200, 0, true",
        "1, -, -, 7201, 0, false",
        "0, -, -, 20, 45, false",
        "11, -, -, 20, 45, false",
        "-, -, -, 20, 45, false",
        "3, -, -, 20, -, false",
        "3, -, -, 20, 601, false",
        "3, -, -, 20, -1, false",
    })
    void mucTieuCuaBaiTinhGio(
            Integer sets, Integer repMin, Integer repMax, Integer seconds, Integer rest, boolean valid) {
        assertTarget(MeasurementType.DURATION, new SelectedExercise(1, sets, repMin, repMax, seconds, rest), valid);
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
        "8, 12, -, true", "8, 8, -, true", "1, 100, -, true", "0, 12, -, false", "8, 101, -, false",
        "12, 8, -, false", "8, -, -, false", "-, 12, -, false", "8, 12, 30, false", "-, -, 30, false",
    })
    void mucTieuCuaBaiTinhLan(Integer repMin, Integer repMax, Integer seconds, boolean valid) {
        assertTarget(MeasurementType.REPS, new SelectedExercise(1, 3, repMin, repMax, seconds, 60), valid);
    }

    /** 3 và 10 bài thì được, 2 và 11 bài thì không. */
    @ParameterizedTest
    @CsvSource({"2, false", "3, true", "10, true", "11, false"})
    void soBaiTrongBuoi(int count, boolean valid) {
        List<ExerciseFacts> pool = IntStream.rangeClosed(1, 11)
                .mapToObj(id -> facts(id, MeasurementType.REPS, false, "CORE")).toList();
        List<SelectedExercise> items = IntStream.rangeClosed(1, count).mapToObj(id -> reps(id, 1)).toList();

        assertThat(validate(pool, items, List.of(), 180)).extracting(PlanViolation::code)
                .isEqualTo(valid ? List.of() : List.of(PlanViolation.Code.EXERCISE_COUNT));
    }

    /** 5 phút + 3 × (60 + 3 × (40 + 60)) giây = 23 phút: vừa bằng giới hạn thì được. */
    @ParameterizedTest
    @CsvSource({"23, true", "22, false"})
    void thoiLuongBangGioiHanThiDuoc(int maxMinutes, boolean valid) {
        List<ExerciseFacts> pool = IntStream.rangeClosed(1, 3)
                .mapToObj(id -> facts(id, MeasurementType.REPS, false, "CORE")).toList();

        assertThat(validate(pool, List.of(reps(1, 3), reps(2, 3), reps(3, 3)), List.of(), maxMinutes))
                .isEqualTo(valid ? List.of()
                        : List.of(new PlanViolation(PlanViolation.Code.DURATION_EXCEEDED, 1, null, null)));
    }

    /** Nơi gọi gửi lại cho AI đúng buổi và đúng bài bị sai. */
    @Test
    void loiChiRoBuoiBaiVaNhomCo() {
        List<ExerciseFacts> pool = List.of(facts(1, MeasurementType.REPS, false, "CORE"),
                facts(2, MeasurementType.REPS, false, "CORE"), facts(3, MeasurementType.REPS, false, "CALVES"));

        assertThat(validate(pool, List.of(reps(1, 3), reps(2, 3), reps(99, 3)), List.of("CALVES", "CORE"), 45))
                .containsExactly(
                        new PlanViolation(PlanViolation.Code.EXERCISE_NOT_ALLOWED, 1, 99L, null),
                        new PlanViolation(PlanViolation.Code.FOCUS_NOT_COVERED, null, null, "CALVES"));
    }

    // ---------------------------------------------------------------- bộ quy tắc

    @ParameterizedTest(name = "{0}")
    @MethodSource("ruleCases")
    void boQuyTac(String name, JsonNode input, JsonNode expected) {
        RuleSelection result = RuleBasedExerciseSelector.select(request(input));

        Map<String, Object> actual = new LinkedHashMap<>();
        actual.put("error", result.failure() == null ? null : result.failure().name());
        actual.put("sessions", result.failure() != null ? null : result.sessions().stream()
                .map(session -> session.stream().map(ExerciseSelectionTests::toMap).toList()).toList());
        actual.put("estimatedMinutes", result.failure() != null ? null : result.sessions().stream()
                .map(session -> SessionDurationEstimator.estimateMinutes(session, BY_ID)).toList());
        assertThat(AlgorithmCases.JSON.<JsonNode>valueToTree(actual)).isEqualTo(expected);
    }

    /** Kết quả không phụ thuộc thứ tự bài đọc từ CSDL. */
    @ParameterizedTest(name = "{0}")
    @MethodSource("ruleCases")
    void khongPhuThuocThuTuDanhSachBai(String name, JsonNode input, JsonNode expected) {
        ExerciseSelectionRequest request = request(input);
        ExerciseSelectionRequest reversed = new ExerciseSelectionRequest(request.goal(), request.level(),
                request.sessions().stream().map(session -> new ExerciseSelectionRequest.Session(
                        session.template(), session.candidates().reversed())).toList(),
                request.focusMuscles(), request.favoriteExerciseIds(), request.maxSessionMinutes());

        assertThat(RuleBasedExerciseSelector.select(reversed)).isEqualTo(RuleBasedExerciseSelector.select(request));
    }

    /**
     * Mọi mục tiêu, trình độ, kiểu lịch, mức va đập với tối đa một chấn thương, một nhóm cơ cần cải thiện, 30–90 phút:
     * kết quả nào cũng qua bộ kiểm tra; chỉ thất bại ở kiểu lịch mỗi buổi một nhóm cơ (BR-55, BR-56).
     */
    @Test
    void moiToHopRaKeHoachHopLe() {
        List<Set<BodyRegion>> injuries = new ArrayList<>(List.of(Set.of()));
        Arrays.stream(BodyRegion.values()).forEach(region -> injuries.add(Set.of(region)));
        List<List<String>> focuses = new ArrayList<>(List.of(List.of()));
        RuleBasedExerciseSelector.MUSCLE_ORDER.forEach(muscle -> focuses.add(List.of(muscle)));

        int total = 0;
        Map<String, Integer> failures = new HashMap<>();
        for (SplitCatalog.Goal goal : CATALOG.goals()) {
            for (String splitCode : goal.requiresTrainer() ? Set.<String>of() : goal.splitPriorities().keySet()) {
                SplitCatalog.Split split = CATALOG.split(splitCode);
                for (Level level : Level.values()) {
                    if (!split.fits(level)) {
                        continue;
                    }
                    int count = split.sessionCounts().stream()
                            .filter(n -> n <= AlgorithmCases.MAX_SESSIONS.get(level)).max(Integer::compare).orElseThrow();
                    for (Set<BodyRegion> injured : injuries) {
                        for (ImpactLevel impact : ImpactLevel.values()) {
                            List<ExerciseSelectionRequest.Session> sessions =
                                    sessions(split, count, new CandidateFilter(injured, impact), level);
                            for (List<String> focus : focuses) {
                                for (int minutes : new int[] {30, 45, 60, 90}) {
                                    ExerciseSelectionRequest request = new ExerciseSelectionRequest(
                                            goal.code(), level, sessions, focus, Set.of(), minutes);
                                    RuleSelection result = RuleBasedExerciseSelector.select(request);
                                    total++;
                                    if (result.failure() != null) {
                                        failures.merge(splitCode + " " + result.failure(), 1, Integer::sum);
                                    } else {
                                        List<PlanViolation> violations =
                                                PlanValidator.validate(result.sessions(), request, BY_ID);
                                        if (!violations.isEmpty()) {
                                            throw new AssertionError(goal.code() + " " + splitCode + " " + level + " "
                                                    + injured + " " + impact + " " + focus + " " + minutes + ": "
                                                    + violations);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        assertThat(total).isEqualTo(71280);
        assertThat(failures).isEqualTo(Map.of("BRO_SPLIT NOT_ENOUGH_EXERCISES", 288));
    }

    /** Thời gian chỉ đủ 3 trong 4 bài: bài yêu thích dù đơn khớp vẫn được chọn, bài phức hợp mã lớn nhất bị bỏ. */
    @Test
    void baiYeuThichTruocBaiPhucHop() {
        List<ExerciseFacts> pool = List.of(strength(1, Mechanic.COMPOUND, "CORE"),
                strength(2, Mechanic.COMPOUND, "CORE"), strength(3, Mechanic.COMPOUND, "CORE"),
                strength(4, Mechanic.ISOLATION, "CORE"));

        assertThat(selectIds(List.of(), Set.of(), session(pool, "CORE"))).containsExactly(List.of(1L, 2L, 3L));
        assertThat(selectIds(List.of(), Set.of(4L), session(pool, "CORE"))).containsExactly(List.of(1L, 2L, 4L));
    }

    /** Bài chưa dùng trong tuần được chọn trước cả bài yêu thích đã dùng. */
    @Test
    void baiItDungTrongTuanDuocChonTruoc() {
        List<ExerciseFacts> pool = IntStream.rangeClosed(1, 6)
                .mapToObj(id -> strength(id, Mechanic.COMPOUND, "CORE")).toList();

        assertThat(selectIds(List.of(), Set.of(1L), session(pool, "CORE"), session(pool, "CORE")))
                .containsExactly(List.of(1L, 2L, 3L), List.of(4L, 5L, 6L));
    }

    /** Đùi trước đã tập ở buổi 1 nên buổi 2 ưu tiên bắp chân, dù thứ tự chung xếp đùi trước đứng đầu. */
    @Test
    void nhomCanCaiThienChuaTapTrongTuanDuocUuTien() {
        List<ExerciseFacts> quads = IntStream.rangeClosed(1, 6)
                .mapToObj(id -> strength(id, Mechanic.COMPOUND, "QUADS")).toList();
        List<ExerciseFacts> both = new ArrayList<>(quads);
        IntStream.rangeClosed(7, 9).forEach(id -> both.add(strength(id, Mechanic.COMPOUND, "CALVES")));

        assertThat(selectIds(List.of("QUADS", "CALVES"), Set.of(),
                session(quads, "QUADS"), session(both, "QUADS", "CALVES")))
                .containsExactly(List.of(1L, 2L, 3L), List.of(7L, 4L, 8L));
    }

    /** Thêm nhóm cơ vào danh mục mà quên bộ quy tắc thì nhóm đó sẽ không bao giờ được chọn bài. */
    @Test
    void thuTuNhomCoKhopDanhMuc() {
        assertThat(RuleBasedExerciseSelector.MUSCLE_ORDER)
                .containsExactlyInAnyOrderElementsOf(AlgorithmCases.seedMuscleGroups());
    }

    /** Mọi mục tiêu hệ thống tự soạn đều có số hiệp, số lần; Thi đấu do PT soạn thì báo lỗi, không trả kế hoạch rỗng. */
    @Test
    void mucTieuThiDauThiBaoLoi() {
        SplitCatalog.Split split = CATALOG.split("FULL_BODY");
        List<ExerciseSelectionRequest.Session> sessions =
                sessions(split, 3, new CandidateFilter(Set.of(), ImpactLevel.HIGH), Level.ADVANCED);
        for (SplitCatalog.Goal goal : CATALOG.goals()) {
            ExerciseSelectionRequest request = new ExerciseSelectionRequest(
                    goal.code(), Level.ADVANCED, sessions, List.of(), Set.of(), 60);
            if (goal.requiresTrainer()) {
                assertThat(goal.code()).isEqualTo("COMPETITION");
                assertThatThrownBy(() -> RuleBasedExerciseSelector.select(request))
                        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("COMPETITION");
            } else {
                assertThat(RuleBasedExerciseSelector.select(request).failure()).isNull();
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Level.class)
    void itHonBaUngVienThiBaoThieuBai(Level level) {
        ExerciseSelectionRequest request = new ExerciseSelectionRequest("STRENGTH", level,
                List.of(new ExerciseSelectionRequest.Session(
                        new SplitCatalog.Template("T", ExerciseCategory.STRENGTH, Set.of("CORE")),
                        List.of(facts(1, MeasurementType.REPS, false, "CORE"),
                                facts(2, MeasurementType.REPS, false, "CORE")))),
                List.of(), Set.of(), 90);

        assertThat(RuleBasedExerciseSelector.select(request))
                .isEqualTo(RuleSelection.failed(RuleSelection.Failure.NOT_ENOUGH_EXERCISES));
    }

    // ---------------------------------------------------------------- hỗ trợ

    /** 30 phút với 3 × 8–12 nghỉ 75 giây: vừa đủ 3 bài. */
    private static List<List<Long>> selectIds(
            List<String> focus, Set<Long> favorites, ExerciseSelectionRequest.Session... sessions) {
        return RuleBasedExerciseSelector.select(new ExerciseSelectionRequest(
                        "FAT_LOSS", Level.ADVANCED, List.of(sessions), focus, favorites, 30))
                .sessions().stream()
                .map(items -> items.stream().map(SelectedExercise::exerciseId).toList()).toList();
    }

    private static ExerciseSelectionRequest.Session session(List<ExerciseFacts> pool, String... muscles) {
        return new ExerciseSelectionRequest.Session(
                new SplitCatalog.Template("T", ExerciseCategory.STRENGTH, Set.of(muscles)), pool);
    }

    private static ExerciseFacts strength(long id, Mechanic mechanic, String muscle) {
        return new ExerciseFacts(id, ExerciseCategory.STRENGTH, mechanic, Level.ADVANCED, ImpactLevel.LOW,
                MeasurementType.REPS, false, Set.of(muscle), Set.of(), Set.of(), true);
    }

    private static void assertTarget(MeasurementType measurement, SelectedExercise item, boolean valid) {
        List<ExerciseFacts> pool = List.of(facts(1, measurement, false, "CORE"),
                facts(2, MeasurementType.REPS, false, "CORE"), facts(3, MeasurementType.REPS, false, "CORE"));

        assertThat(validate(pool, List.of(item, reps(2, 1), reps(3, 1)), List.of(), 10_000))
                .isEqualTo(valid ? List.of()
                        : List.of(new PlanViolation(PlanViolation.Code.INVALID_TARGET, 1, 1L, null)));
    }

    private static List<PlanViolation> validate(
            List<ExerciseFacts> pool, List<SelectedExercise> items, List<String> focus, int maxMinutes) {
        SplitCatalog.Template template =
                new SplitCatalog.Template("T", ExerciseCategory.STRENGTH, Set.of("CORE", "CALVES"));
        return PlanValidator.validate(List.of(items),
                new ExerciseSelectionRequest("STRENGTH", Level.ADVANCED,
                        List.of(new ExerciseSelectionRequest.Session(template, pool)), focus, Set.of(), maxMinutes),
                pool.stream().collect(Collectors.toMap(ExerciseFacts::id, exercise -> exercise)));
    }

    private static SelectedExercise reps(long id, int sets) {
        return new SelectedExercise(id, sets, 8, 10, null, 60);
    }

    private static ExerciseFacts facts(long id, MeasurementType measurement, boolean perSide, String muscle) {
        return new ExerciseFacts(id, ExerciseCategory.STRENGTH, Mechanic.COMPOUND, Level.BEGINNER, ImpactLevel.LOW,
                measurement, perSide, Set.of(muscle), Set.of(), Set.of(), true);
    }

    private static List<ExerciseSelectionRequest.Session> sessions(
            SplitCatalog.Split split, int count, CandidateFilter filter, Level level) {
        return split.sequence(count).stream().map(template -> new ExerciseSelectionRequest.Session(
                template, filter.forSession(template, level, EXERCISES))).toList();
    }

    private static ExerciseSelectionRequest request(JsonNode input) {
        Level level = Level.valueOf(input.get("level").asString());
        CandidateFilter filter = new CandidateFilter(AlgorithmCases.regions(input.get("injuredRegions")),
                ImpactLevel.valueOf(input.get("maxImpactLevel").asString()));
        return new ExerciseSelectionRequest(
                input.has("goal") ? input.get("goal").asString() : "STRENGTH", level,
                sessions(CATALOG.split(input.get("split").asString()), input.get("sessionCount").asInt(), filter, level),
                AlgorithmCases.strings(input.get("focusMuscles")),
                input.has("favorites") ? AlgorithmCases.strings(input.get("favorites")).stream()
                        .map(AlgorithmCases::idOf).collect(Collectors.toSet()) : Collections.emptySet(),
                input.get("maxSessionMinutes").asInt());
    }

    private static SelectedExercise item(JsonNode node) {
        return new SelectedExercise(
                AlgorithmCases.idOf(node.has("exercise") ? node.get("exercise") : node.get("exerciseId")),
                integer(node, "sets"), integer(node, "repMin"), integer(node, "repMax"),
                integer(node, "durationSeconds"), integer(node, "restSeconds"));
    }

    private static Integer integer(JsonNode node, String field) {
        return node.has(field) ? node.get(field).asInt() : null;
    }

    private static Map<String, Object> toMap(SelectedExercise item) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("exercise", AlgorithmCases.nameOf(item.exerciseId()));
        map.put("sets", item.sets());
        if (item.repMin() != null) {
            map.put("repMin", item.repMin());
        }
        if (item.repMax() != null) {
            map.put("repMax", item.repMax());
        }
        if (item.durationSeconds() != null) {
            map.put("durationSeconds", item.durationSeconds());
        }
        map.put("restSeconds", item.restSeconds());
        return map;
    }
}

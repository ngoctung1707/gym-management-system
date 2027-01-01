package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.exercise.MeasurementType;
import com.gym.exercise.Mechanic;
import com.gym.plan.domain.PlanIssue.Code;
import com.gym.plan.domain.TrainerPlanChecker.Limits;
import com.gym.plan.domain.TrainerPlanChecker.Result;
import com.gym.plan.domain.TrainerPlanChecker.Session;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** UC-PLAN-07, bước 4. */
@Tag("algorithm")
class TrainerPlanCheckerTests {

    private static final Limits LIMITS =
            new Limits(Set.of(1, 2, 3, 5, 7), 60, Set.of(BodyRegion.SHOULDER), ImpactLevel.MODERATE, false, false);

    /** Bài 1–3 đùi, 4–6 ngực, 7 ngực hại vai, 8 đùi va đập cao, 9 ngực đã ẩn, 10 vừa hại vai vừa va đập cao. */
    private static final Map<Long, ExerciseFacts> EXERCISES = List.of(
                    exercise(1, "QUADS", ImpactLevel.LOW, true), exercise(2, "QUADS", ImpactLevel.LOW, true),
                    exercise(3, "QUADS", ImpactLevel.MODERATE, true), exercise(4, "CHEST", ImpactLevel.LOW, true),
                    exercise(5, "CHEST", ImpactLevel.LOW, true), exercise(6, "CHEST", ImpactLevel.LOW, true),
                    exercise(7, "CHEST", ImpactLevel.LOW, true, BodyRegion.SHOULDER, BodyRegion.NECK),
                    exercise(8, "QUADS", ImpactLevel.HIGH, true), exercise(9, "CHEST", ImpactLevel.LOW, false),
                    exercise(10, "CHEST", ImpactLevel.HIGH, true, BodyRegion.SHOULDER))
            .stream().collect(Collectors.toMap(ExerciseFacts::id, Function.identity()));

    private static final Session LEGS_MONDAY = session("QUADS", 1, 1, 2, 3);
    private static final Session CHEST_WEDNESDAY = session("CHEST", 3, 4, 5, 6);

    @Test
    void keHoachOnThiKhongCoVanDe() {
        Result result = check(LEGS_MONDAY, CHEST_WEDNESDAY);

        assertThat(result.issues()).isEmpty();
        assertThat(result.canSave()).isTrue();
        // 5 phút khởi động + 3 bài × [1 phút + 3 × (4 giây × 10 + 60 giây)]
        assertThat(result.estimatedMinutes()).containsExactly(23, 23);
    }

    @Test
    void ngayNghiCoDinhBiChan() {
        assertThat(check(LEGS_MONDAY, session("CHEST", 4, 4, 5, 6)).issues())
                .containsExactly(PlanIssue.ofSession(IssueSeverity.BLOCKING, Code.REST_DAY_LOCKED, 2));
    }

    /** BR-22 theo vòng tuần, không phụ thuộc buổi nào đứng trước trong danh sách. */
    @ParameterizedTest
    @CsvSource({"1, 2, 1, 2", "2, 1, 2, 1", "7, 1, 1, 2", "1, 7, 2, 1"})
    void haiBuoiChungNhomCoOHaiNgayLienKe(int firstDay, int secondDay, int session, int next) {
        Result result = check(session("QUADS", firstDay, 1, 2, 3), session("QUADS", secondDay, 1, 2, 3));

        assertThat(result.issues()).containsExactly(
                PlanIssue.between(IssueSeverity.BLOCKING, Code.RECOVERY_CONFLICT, session, next));
        assertThat(result.canSave()).isFalse();
    }

    @Test
    void cachMotNgayHoacChiCoMotBuoiThiDuoc() {
        assertThat(check(session("QUADS", 1, 1, 2, 3), session("QUADS", 3, 1, 2, 3)).issues()).isEmpty();
        assertThat(check(LEGS_MONDAY).issues()).isEmpty();
    }

    /** PT thêm bài ngực vào buổi chân, hôm sau là buổi ngực: chỉ nhắc, PT tự quyết. */
    @Test
    void trungNhomCoDoBaiThemChiCanhBao() {
        Result result = check(session("QUADS", 1, 1, 2, 4), session("CHEST", 2, 4, 5, 6));

        assertThat(result.issues())
                .containsExactly(PlanIssue.between(IssueSeverity.WARNING, Code.MUSCLE_OVERLAP, 1, 2));
        assertThat(result.canSave()).isTrue();
        assertThat(check(LEGS_MONDAY, session("CHEST", 2, 4, 5, 6)).issues()).isEmpty();
    }

    @Test
    void baiChongChiDinhPhaiCoLyDo() {
        Result without = check(session("CHEST", 1, 4, 5, 7));
        assertThat(without.issues()).containsExactly(
                PlanIssue.ofExercise(IssueSeverity.NEEDS_REASON, Code.CONTRAINDICATED, 1, 7));
        assertThat(without.canSave()).isFalse();

        // Ghi lý do rồi thì vẫn nhắc nhưng lưu được
        Result with = check(withReason("CHEST", 1, "Tập nhẹ, có kèm", 4, 5, 7));
        assertThat(with.issues()).containsExactly(
                PlanIssue.ofExercise(IssueSeverity.WARNING, Code.CONTRAINDICATED, 1, 7));
        assertThat(with.canSave()).isTrue();
    }

    @Test
    void baiVuotMucVaDapPhaiCoLyDo() {
        assertThat(check(session("QUADS", 1, 1, 2, 8)).issues()).containsExactly(
                PlanIssue.ofExercise(IssueSeverity.NEEDS_REASON, Code.IMPACT_TOO_HIGH, 1, 8));
    }

    @Test
    void motLyDoChoCaHaiCanhBaoCuaMotBai() {
        assertThat(check(session("CHEST", 1, 4, 5, 10)).issues()).extracting(PlanIssue::code, PlanIssue::severity)
                .containsExactly(
                        tuple(Code.CONTRAINDICATED, IssueSeverity.NEEDS_REASON),
                        tuple(Code.IMPACT_TOO_HIGH, IssueSeverity.NEEDS_REASON));
        assertThat(check(withReason("CHEST", 1, "Có kèm", 4, 5, 10)).canSave()).isTrue();
    }

    @Test
    void baiDaAnBiChanKeCaKhiCoLyDo() {
        assertThat(check(withReason("CHEST", 1, "Vẫn muốn dùng", 4, 5, 9)).issues()).containsExactly(
                PlanIssue.ofExercise(IssueSeverity.BLOCKING, Code.EXERCISE_UNAVAILABLE, 1, 9));
    }

    @Test
    void quaThoiLuongVaSoBaiChiCanhBao() {
        Limits short22 = new Limits(Set.of(1), 22, Set.of(), ImpactLevel.HIGH, false, false);
        Limits short23 = new Limits(Set.of(1), 23, Set.of(), ImpactLevel.HIGH, false, false);

        assertThat(TrainerPlanChecker.check(List.of(LEGS_MONDAY), short22, EXERCISES).issues())
                .containsExactly(PlanIssue.ofSession(IssueSeverity.WARNING, Code.DURATION_EXCEEDED, 1));
        assertThat(TrainerPlanChecker.check(List.of(LEGS_MONDAY), short23, EXERCISES).issues()).isEmpty();
        assertThat(check(session("QUADS", 1, 1, 2)).issues())
                .containsExactly(PlanIssue.ofSession(IssueSeverity.WARNING, Code.EXERCISE_COUNT, 1));
    }

    @Test
    void hoSoDoiVaChiSoCuChiCanhBao() {
        Limits changed = new Limits(Set.of(1), 60, Set.of(), ImpactLevel.HIGH, true, true);

        Result result = TrainerPlanChecker.check(List.of(LEGS_MONDAY), changed, EXERCISES);

        assertThat(result.issues()).extracting(PlanIssue::code)
                .containsExactly(Code.PROFILE_CHANGED, Code.MEASUREMENT_STALE);
        assertThat(result.canSave()).isTrue();
    }

    /** Nơi gọi lấy vấn đề đầu tiên làm mã lỗi. */
    @Test
    void vanDeNangDungTruoc() {
        assertThat(check(session("CHEST", 1, 4, 7), session("CHEST", 4, 4, 5, 6)).issues())
                .extracting(PlanIssue::severity)
                .containsExactly(IssueSeverity.BLOCKING, IssueSeverity.NEEDS_REASON, IssueSeverity.WARNING);
    }

    private static Result check(Session... sessions) {
        return TrainerPlanChecker.check(Arrays.asList(sessions), LIMITS, EXERCISES);
    }

    private static Session session(String muscle, int day, long... exerciseIds) {
        return withReason(muscle, day, null, exerciseIds);
    }

    private static Session withReason(String muscle, int day, String reason, long... exerciseIds) {
        return new Session(Set.of(muscle), new EditedSession(1, day, LongStream.of(exerciseIds)
                .mapToObj(id -> new EditedExercise(new SelectedExercise(id, 3, 8, 10, null, 60), reason)).toList()));
    }

    private static ExerciseFacts exercise(
            long id, String muscle, ImpactLevel impact, boolean available, BodyRegion... contraindications) {
        return new ExerciseFacts(id, ExerciseCategory.STRENGTH, Mechanic.COMPOUND, Level.BEGINNER, impact,
                MeasurementType.REPS, false, Set.of(muscle), Set.of(), Set.of(contraindications), available);
    }
}

package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.Level;
import com.gym.plan.domain.PlanImpactCalculator.Change;
import com.gym.plan.domain.PlanImpactCalculator.CurrentPlan;
import com.gym.plan.domain.PlanImpactCalculator.Wishes;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** BR-25: đổi hồ sơ tập thì kế hoạch đang chạy ra sao, theo đúng thứ tự xét đã duyệt. */
@Tag("algorithm")
class PlanImpactCalculatorTests {

    private static final SplitSchedulingService SCHEDULING =
            new SplitSchedulingService(AlgorithmCases.seedCatalog(), AlgorithmCases.MAX_SESSIONS);

    /** Toàn thân 3 buổi thứ 2, 4, 6; có bài chống chỉ định với gối; buổi dài nhất 55 phút. */
    private static final CurrentPlan PLAN = new CurrentPlan("FAT_LOSS", Level.BEGINNER, "FULL_BODY",
            List.of(1, 3, 5), Set.of(1, 3, 5), 55, 60, Set.of(BodyRegion.KNEE), false);

    static Stream<Arguments> changes() {
        return Stream.of(
                Arguments.of("không đổi gì", wishes(Set.of(1, 3, 5)), PlanImpact.NONE, null),
                Arguments.of("chỉ tăng thời lượng",
                        new Wishes("FAT_LOSS", Level.BEGINNER, Set.of(1, 3, 5), 90, Set.of()), PlanImpact.NONE, null),
                Arguments.of("thời lượng bằng đúng buổi dài nhất",
                        new Wishes("FAT_LOSS", Level.BEGINNER, Set.of(1, 3, 5), 55, Set.of()), PlanImpact.NONE, null),
                Arguments.of("thời lượng ngắn hơn một phút",
                        new Wishes("FAT_LOSS", Level.BEGINNER, Set.of(1, 3, 5), 54, Set.of()),
                        PlanImpact.NEW_PLAN_NEEDED, null),
                Arguments.of("đổi mục tiêu",
                        new Wishes("MAINTENANCE", Level.BEGINNER, Set.of(1, 3, 5), 60, Set.of()),
                        PlanImpact.NEW_PLAN_NEEDED, null),
                Arguments.of("đổi trình độ",
                        new Wishes("FAT_LOSS", Level.INTERMEDIATE, Set.of(1, 3, 5), 60, Set.of()),
                        PlanImpact.NEW_PLAN_NEEDED, null),
                Arguments.of("đau đúng vùng có bài chống chỉ định",
                        new Wishes("FAT_LOSS", Level.BEGINNER, Set.of(1, 3, 5), 60, Set.of(BodyRegion.KNEE)),
                        PlanImpact.NEW_PLAN_NEEDED, null),
                Arguments.of("đau vùng không bài nào đụng tới",
                        new Wishes("FAT_LOSS", Level.BEGINNER, Set.of(1, 3, 5), 60, Set.of(BodyRegion.WRIST)),
                        PlanImpact.NONE, null),
                Arguments.of("dời ngày, vẫn 3 buổi Toàn thân", wishes(Set.of(2, 4, 6)),
                        PlanImpact.DAYS_CHANGED_NEXT_WEEK, List.of(2, 4, 6)),
                Arguments.of("bớt một ngày nên chỉ còn 2 buổi", wishes(Set.of(1, 3)),
                        PlanImpact.NEW_PLAN_NEEDED, null),
                // Ngày cũ vẫn rảnh nhưng nay tập được 4 buổi: phải xác định lại lịch, không giữ nguyên.
                Arguments.of("thêm ngày nên tập được nhiều buổi hơn", wishes(Set.of(1, 2, 4, 5)),
                        PlanImpact.NEW_PLAN_NEEDED, null),
                Arguments.of("vừa đổi ngày vừa đổi mục tiêu",
                        new Wishes("MAINTENANCE", Level.BEGINNER, Set.of(2, 4, 6), 60, Set.of()),
                        PlanImpact.NEW_PLAN_NEEDED, null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("changes")
    void anhHuongTheoBr25(String name, Wishes wishes, PlanImpact impact, List<Integer> days) {
        assertThat(compare(PLAN, wishes)).isEqualTo(new Change(impact, days));
    }

    /** Thêm ngày rảnh mà dãy ngày tốt nhất vẫn như cũ: chỉ cập nhật ảnh chụp. */
    @Test
    void themNgayRanhNhungDayNgayKhongDoi() {
        CurrentPlan mobility = new CurrentPlan(
                "MOBILITY", Level.BEGINNER, "MOBILITY", List.of(1), Set.of(1), 40, 60, Set.of(), false);
        Wishes sameBest = new Wishes("MOBILITY", Level.BEGINNER, Set.of(1, 2), 60, Set.of());

        SplitOptions options = SCHEDULING.determineSplitOptions("MOBILITY", Level.BEGINNER, Set.of(1, 2), null);

        assertThat(options.sessionCount()).isOne();
        assertThat(options.options().getFirst().sessions()).extracting(PlacedSession::dayOfWeek).containsExactly(1);
        assertThat(compare(mobility, sameBest)).isEqualTo(new Change(PlanImpact.NONE, null));
    }

    /** Kiểu lịch của kế hoạch không còn trong danh sách, dù số buổi như cũ. */
    @Test
    void kieuLichKhongConPhuHopThiPhaiTaoMoi() {
        CurrentPlan other = new CurrentPlan("FAT_LOSS", Level.BEGINNER, "MOBILITY",
                List.of(1, 3, 5), Set.of(1, 3, 5), 55, 60, Set.of(), false);

        assertThat(compare(other, wishes(Set.of(2, 4, 6))).impact()).isEqualTo(PlanImpact.NEW_PLAN_NEEDED);
    }

    @Test
    void mucTieuDoHuanLuyenVienSoanThiKhongTuDoiNgay() {
        CurrentPlan competition = new CurrentPlan("COMPETITION", Level.ADVANCED, "UPPER_LOWER",
                List.of(1, 2, 4, 5), Set.of(1, 2, 4, 5), 60, 60, Set.of(), false);

        assertThat(compare(competition, new Wishes("COMPETITION", Level.ADVANCED, Set.of(1, 2, 4, 6), 60, Set.of()))
                .impact()).isEqualTo(PlanImpact.NEW_PLAN_NEEDED);
    }

    /** PT xếp buổi vào thứ Ba; thuật toán tự xếp thì chọn thứ Hai. */
    @Test
    void ngayDoPtXepDuocGiuKhiVanConRanh() {
        CurrentPlan byTrainer = new CurrentPlan(
                "MOBILITY", Level.BEGINNER, "MOBILITY", List.of(2), Set.of(2), 40, 60, Set.of(), true);
        CurrentPlan bySystem = new CurrentPlan(
                "MOBILITY", Level.BEGINNER, "MOBILITY", List.of(2), Set.of(2), 40, 60, Set.of(), false);
        Wishes moreDays = new Wishes("MOBILITY", Level.BEGINNER, Set.of(1, 2), 60, Set.of());
        Wishes otherDay = new Wishes("MOBILITY", Level.BEGINNER, Set.of(1), 60, Set.of());

        assertThat(compare(byTrainer, moreDays)).isEqualTo(new Change(PlanImpact.NONE, null));
        assertThat(compare(bySystem, moreDays))
                .isEqualTo(new Change(PlanImpact.DAYS_CHANGED_NEXT_WEEK, List.of(1)));
        assertThat(compare(byTrainer, otherDay))
                .isEqualTo(new Change(PlanImpact.DAYS_CHANGED_NEXT_WEEK, List.of(1)));
    }

    /** Số buổi tập được nhiều hơn thì vẫn theo quy tắc chung, kể cả khi PT đã duyệt. */
    @Test
    void ptDaDuyetNhungTapDuocNhieuBuoiHon() {
        CurrentPlan plan = new CurrentPlan("FAT_LOSS", Level.BEGINNER, "FULL_BODY",
                List.of(1, 3, 5), Set.of(1, 3, 5), 55, 60, Set.of(), true);

        assertThat(compare(plan, wishes(Set.of(1, 2, 3, 4, 5))).impact()).isEqualTo(PlanImpact.NEW_PLAN_NEEDED);
    }

    /** PT cố ý để buổi 70 phút trong khi hội viên khai 60. */
    @Test
    void buoiDaiDoPtChiBiTinhKhiGiamThoiLuong() {
        CurrentPlan plan = new CurrentPlan("FAT_LOSS", Level.BEGINNER, "FULL_BODY",
                List.of(1, 3, 5), Set.of(1, 3, 5), 70, 60, Set.of(), true);
        CurrentPlan notReviewed = new CurrentPlan("FAT_LOSS", Level.BEGINNER, "FULL_BODY",
                List.of(1, 3, 5), Set.of(1, 3, 5), 70, 60, Set.of(), false);

        assertThat(compare(plan, minutes(60)).impact()).isEqualTo(PlanImpact.NONE);
        assertThat(compare(plan, minutes(65)).impact()).isEqualTo(PlanImpact.NONE);
        assertThat(compare(plan, minutes(59)).impact()).isEqualTo(PlanImpact.NEW_PLAN_NEEDED);
        assertThat(compare(notReviewed, minutes(60)).impact()).isEqualTo(PlanImpact.NEW_PLAN_NEEDED);
    }

    private static Wishes minutes(int max) {
        return new Wishes("FAT_LOSS", Level.BEGINNER, Set.of(1, 3, 5), max, Set.of());
    }

    private static Wishes wishes(Set<Integer> days) {
        return new Wishes("FAT_LOSS", Level.BEGINNER, days, 60, Set.of());
    }

    private static Change compare(CurrentPlan plan, Wishes wishes) {
        return PlanImpactCalculator.compare(plan, wishes, () -> SCHEDULING.determineSplitOptions(
                wishes.goal(), wishes.level(), wishes.availableDays(), null));
    }
}

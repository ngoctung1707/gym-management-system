package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import java.util.Collection;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** BR-56: bỏ kiểu lịch có buổi dưới 3 bài ứng viên khi còn kiểu khác. */
@Tag("algorithm")
class UsableSplitTests {

    private static final Collection<ExerciseFacts> EXERCISES = AlgorithmCases.exercises();
    private static final SplitSchedulingService SCHEDULING =
            new SplitSchedulingService(AlgorithmCases.seedCatalog(), AlgorithmCases.MAX_SESSIONS);

    /** Tăng cơ, rảnh 5 ngày: đủ sức thì có cả kiểu mỗi buổi một nhóm cơ. */
    private static final SplitOptions FIVE_DAYS =
            SCHEDULING.determineSplitOptions("MUSCLE_GAIN", Level.INTERMEDIATE, Set.of(1, 2, 3, 4, 5), null);

    @Test
    void khoeManhThiGiuNguyen() {
        assertThat(FIVE_DAYS.options()).extracting(option -> option.split().code())
                .containsExactly("UL_PPL", "BRO_SPLIT");
        assertThat(keepUsable(Set.of(), FIVE_DAYS)).isEqualTo(FIVE_DAYS);
    }

    @Test
    void dauVaiThiBoKieuMoiBuoiMotNhomCo() {
        assertThat(keepUsable(Set.of(BodyRegion.SHOULDER), FIVE_DAYS).options())
                .extracting(option -> option.split().code()).doesNotContain("BRO_SPLIT").isNotEmpty();
    }

    /** Kiểu bị bỏ đang là kiểu đề xuất: kiểu còn lại đứng đầu phải nhận vai đó. */
    @Test
    void datLaiKieuDeXuat() {
        SplitOption bro = FIVE_DAYS.options().get(1);
        SplitOption ulPpl = FIVE_DAYS.options().get(0);
        SplitOptions swapped = new SplitOptions(false, 5, java.util.List.of(
                new SplitOption(bro.split(), true, bro.sessions()),
                new SplitOption(ulPpl.split(), false, ulPpl.sessions())));

        assertThat(keepUsable(Set.of(BodyRegion.SHOULDER), swapped).options())
                .singleElement().satisfies(option -> {
                    assertThat(option.split().code()).isEqualTo("UL_PPL");
                    assertThat(option.recommended()).isTrue();
                });
    }

    @Test
    void khongKieuNaoDuBaiThiGiuCaDanhSach() {
        assertThat(new CandidateFilter(Set.of(BodyRegion.values()), ImpactLevel.LOW)
                        .keepUsable(FIVE_DAYS, Level.INTERMEDIATE, java.util.List.of()))
                .isEqualTo(FIVE_DAYS);
    }

    private static SplitOptions keepUsable(Set<BodyRegion> injured, SplitOptions options) {
        return new CandidateFilter(injured, ImpactLevel.HIGH).keepUsable(options, Level.INTERMEDIATE, EXERCISES);
    }
}

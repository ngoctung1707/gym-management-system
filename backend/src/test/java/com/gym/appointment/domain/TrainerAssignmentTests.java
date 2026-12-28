package com.gym.appointment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gym.config.IllegalStateTransitionException;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TrainerAssignmentTests {

    private static final LocalDate TODAY = LocalDate.of(2030, 3, 4);
    private static final LocalDate LAST_DAY = TODAY.plusDays(29);

    private final TrainerAssignment assignment =
            TrainerAssignment.start(1L, 2L, 3L, TODAY, LAST_DAY, 4L, Instant.parse("2030-03-04T02:00:00Z"));

    @Test
    void conHieuLucToiHetNgayCuoi() {
        assertThat(assignment.isEffectiveOn(TODAY)).isTrue();
        assertThat(assignment.isEffectiveOn(LAST_DAY)).isTrue();
        assertThat(assignment.isEffectiveOn(LAST_DAY.plusDays(1))).isFalse();
    }

    @Test
    void doiGiuaChungThiKetThucTuHomDo() {
        assignment.end(TODAY.plusDays(5));

        assertThat(assignment.status()).isEqualTo(AssignmentStatus.ENDED);
        assertThat(assignment.endDate()).isEqualTo(TODAY.plusDays(5));
        assertThat(assignment.isEffectiveOn(TODAY)).isFalse();
    }

    /** {@code ck_assignment_dates}: ngày cuối không trước ngày bắt đầu, kể cả khi đồng hồ demo bị tua lùi. */
    @Test
    void ngayCuoiLuonNamTrongKhoangDaPhanCong() {
        assignment.end(TODAY.minusDays(3));
        assertThat(assignment.endDate()).isEqualTo(TODAY);
    }

    @Test
    void ketThucMuonVanGiuNgayCuoiCuaGoi() {
        assignment.end(LAST_DAY.plusDays(10));
        assertThat(assignment.endDate()).isEqualTo(LAST_DAY);
    }

    @Test
    void khongKetThucHaiLan() {
        assignment.end(TODAY);
        assertThatThrownBy(() -> assignment.end(TODAY)).isInstanceOf(IllegalStateTransitionException.class);
    }
}

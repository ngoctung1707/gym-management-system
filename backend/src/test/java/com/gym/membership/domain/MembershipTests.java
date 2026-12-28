package com.gym.membership.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gym.config.IllegalStateTransitionException;
import com.gym.membership.MembershipStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** Máy trạng thái của gói (02 mục 6). Bảo lưu là mức Could nên không có đường tới {@code PAUSED}. */
class MembershipTests {

    private static final LocalDate TODAY = LocalDate.of(2030, 3, 4);
    private static final Instant NOW = Instant.parse("2030-03-04T02:00:00Z");
    private static final Instant DEADLINE = NOW.plusSeconds(900);

    private static final Map<String, Consumer<Membership>> ACTIONS = Map.of(
            "activate", m -> m.activate(MembershipDates.of(TODAY, null, 30), NOW),
            "start", m -> m.start(NOW),
            "expire", Membership::expire,
            "cancel", m -> m.cancel("Hội viên hủy", NOW));

    private static final Map<MembershipStatus, List<String>> ALLOWED = Map.of(
            MembershipStatus.PENDING_PAYMENT, List.of("activate", "cancel"),
            MembershipStatus.UPCOMING, List.of("start"),
            MembershipStatus.ACTIVE, List.of("expire"),
            MembershipStatus.EXPIRED, List.of(),
            MembershipStatus.CANCELLED, List.of());

    @Test
    void chiChuyenTrangThaiTheoSoDo() {
        ALLOWED.forEach((status, allowed) -> ACTIONS.forEach((name, action) -> {
            Membership membership = in(status);
            if (allowed.contains(name)) {
                action.accept(membership);
                assertThat(membership.status()).as("%s từ %s", name, status).isNotEqualTo(status);
            } else {
                assertThatThrownBy(() -> action.accept(membership)).as("%s từ %s", name, status)
                        .isInstanceOf(IllegalStateTransitionException.class);
                assertThat(membership.status()).isEqualTo(status);
            }
        }));
    }

    @Test
    void giuGiaVaNgayDuKienLucDangKy() {
        Membership membership = pending();

        assertThat(membership.status()).isEqualTo(MembershipStatus.PENDING_PAYMENT);
        assertThat(membership.price()).isEqualTo(1_500_000);
        assertThat(membership.startDate()).isEqualTo(TODAY);
        assertThat(membership.endDate()).isEqualTo(TODAY.plusDays(89));
        assertThat(membership.durationDays()).isEqualTo(90);
        assertThat(membership.paymentDeadline()).isEqualTo(DEADLINE);
    }

    @Test
    void kichHoatDungNgayVaTrangThaiMoiTinh() {
        Membership membership = pending();
        MembershipDates dates = MembershipDates.of(TODAY.plusDays(1), TODAY.plusDays(5), 90);

        membership.activate(dates, NOW);

        assertThat(membership.status()).isEqualTo(MembershipStatus.UPCOMING);
        assertThat(membership.startDate()).isEqualTo(TODAY.plusDays(6));
        assertThat(membership.endDate()).isEqualTo(TODAY.plusDays(95));
    }

    @Test
    void quaHanTinhCaDungMocGio() {
        Membership membership = pending();

        assertThat(membership.isPaymentOverdue(DEADLINE.minusMillis(1))).isFalse();
        assertThat(membership.isPaymentOverdue(DEADLINE)).isTrue();
        membership.cancel("Quá hạn thanh toán", DEADLINE);
        assertThat(membership.isPaymentOverdue(DEADLINE.plusSeconds(1))).isFalse();
    }

    private static Membership pending() {
        MembershipPackage chosen = new MembershipPackage(
                new PackageTerms("Gói 3 tháng", null, 90, 1_500_000, 0, 15), NOW);
        return Membership.register(1L, chosen, null, null, MembershipDates.of(TODAY, null, 90), DEADLINE, 2L, NOW);
    }

    private static Membership in(MembershipStatus status) {
        Membership membership = pending();
        switch (status) {
            case PENDING_PAYMENT -> { }
            case UPCOMING -> membership.activate(MembershipDates.of(TODAY, TODAY, 30), NOW);
            case ACTIVE -> membership.activate(MembershipDates.of(TODAY, null, 30), NOW);
            case EXPIRED -> {
                membership.activate(MembershipDates.of(TODAY, null, 30), NOW);
                membership.expire();
            }
            case CANCELLED -> membership.cancel("Hội viên hủy", NOW);
            default -> throw new IllegalArgumentException(status.name());
        }
        return membership;
    }
}

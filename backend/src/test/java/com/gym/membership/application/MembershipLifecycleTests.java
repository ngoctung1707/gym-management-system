package com.gym.membership.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import com.gym.membership.MembershipActivated;
import com.gym.membership.MembershipApi;
import com.gym.membership.MembershipEnded;
import com.gym.membership.MembershipTestSupport;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

/** Kích hoạt sau thanh toán và chuyển ngày (BR-01, BR-02, BR-42, BR-43). */
class MembershipLifecycleTests extends MembershipTestSupport {

    @Autowired
    private MembershipApi memberships;

    @Autowired
    private TransactionTemplate transaction;

    // -------------------------------------------------------------- Kích hoạt

    @Test
    void traTienThiCoHieuLucNgay() throws Exception {
        Person ha = member("ha");
        long id = idOf(register(ha, packageOf(30, 500_000, 0)));

        assertThat(activate(id)).isTrue();

        assertThat(statusOf(id)).isEqualTo("ACTIVE");
        assertThat(events.all())
                .containsExactly(new MembershipActivated(ha.memberId(), id, TODAY, TODAY.plusDays(29)));
        assertThat(activate(id)).as("báo tiền lần hai").isFalse();
        assertThat(events.all()).hasSize(1);
    }

    @Test
    void traTienKhiConGoiThiNoiTiep() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        membership(ha, packageId, "ACTIVE", TODAY.minusDays(20), TODAY.plusDays(9));
        long id = idOf(register(ha, packageId));

        assertThat(activate(id)).isTrue();

        assertThat(statusOf(id)).isEqualTo("UPCOMING");
        assertThat(datesOf(id)).containsExactly(TODAY.plusDays(10), TODAY.plusDays(39));
        assertThat(events.all()).isEmpty();
    }

    /** Đăng ký 23:55 ngày cuối của gói cũ, trả tiền 00:02 hôm sau khi tác vụ chưa chạy: đủ số ngày kể từ hôm nay. */
    @Test
    void ngayHieuLucTinhLaiLucTraTien() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        long old = membership(ha, packageId, "ACTIVE", TODAY.minusDays(29), TODAY);
        clock.set(TODAY + "T23:55:00");
        long id = idOf(register(ha, packageId));
        clock.set(TODAY.plusDays(1) + "T00:02:00");

        assertThat(activate(id)).isTrue();

        assertThat(statusOf(old)).isEqualTo("EXPIRED");
        assertThat(statusOf(id)).isEqualTo("ACTIVE");
        assertThat(datesOf(id)).containsExactly(TODAY.plusDays(1), TODAY.plusDays(30));
    }

    /** Admin đổi thời hạn gói trong lúc chờ: vẫn đủ số ngày lúc đăng ký. */
    @Test
    void giuSoNgayLucDangKy() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        long id = idOf(register(ha, packageId));
        jdbc.update("UPDATE membership_package SET duration_days = 7 WHERE id = ?", packageId);

        activate(id);

        assertThat(datesOf(id)).containsExactly(TODAY, TODAY.plusDays(29));
    }

    @Test
    void goiDaHuyHoacDaCoGoiNoiTiepThiKhongKichHoat() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        long cancelled = idOf(register(ha, packageId));
        cancel(ha, cancelled);
        assertThat(activate(cancelled)).isFalse();
        assertThat(statusOf(cancelled)).isEqualTo("CANCELLED");

        membership(ha, packageId, "ACTIVE", TODAY.minusDays(20), TODAY.plusDays(9));
        long pending = idOf(register(ha, packageId));
        membership(ha, packageId, "UPCOMING", TODAY.plusDays(10), TODAY.plusDays(39));
        assertThat(activate(pending)).isFalse();
        assertThat(statusOf(pending)).isEqualTo("PENDING_PAYMENT");
    }

    @Test
    void quaHanMaChuaBiHuyThiVanKichHoat() throws Exception {
        long id = idOf(register(member("ha"), packageOf(30, 500_000, 0)));
        clock.set(TODAY + "T09:15:30");

        assertThat(activate(id)).isTrue();
        assertThat(statusOf(id)).isEqualTo("ACTIVE");
    }

    @Test
    void kichHoatPhaiNamTrongTransactionCuaThanhToan() {
        assertThatThrownBy(() -> memberships.activatePaid(1)).isInstanceOf(IllegalTransactionStateException.class);
    }

    // ------------------------------------------------------------- Chuyển ngày

    @Test
    void ngayCuoiConHieuLucNgaySauMoiHetHan() throws Exception {
        Person ha = member("ha");
        long id = membership(ha, packageOf(30, 500_000, 0), "ACTIVE", TODAY.minusDays(29), TODAY);

        assertThat(memberships.membersToRollOver(TODAY)).isEmpty();
        assertThat(memberships.rollOver(ha.memberId(), TODAY)).isFalse();
        assertThat(statusOf(id)).isEqualTo("ACTIVE");

        assertThat(memberships.membersToRollOver(TODAY.plusDays(1))).containsExactly(ha.memberId());
        assertThat(memberships.rollOver(ha.memberId(), TODAY.plusDays(1))).isTrue();
        assertThat(statusOf(id)).isEqualTo("EXPIRED");
        assertThat(events.all()).containsExactly(new MembershipEnded(ha.memberId(), id, TODAY, false));
    }

    /** Hai gói đổi trạng thái trong cùng một transaction mà không vướng {@code ux_membership_current}. */
    @Test
    void goiNoiTiepBatDauDungNgayGoiCuHetHan() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        // Gói nối tiếp có id nhỏ hơn: Hibernate ghi theo thứ tự nạp nên thiếu flush ở giữa là lỗi.
        long next = membership(ha, packageId, "UPCOMING", TODAY.plusDays(1), TODAY.plusDays(30));
        long old = membership(ha, packageId, "ACTIVE", TODAY.minusDays(29), TODAY);

        assertThat(memberships.rollOver(ha.memberId(), TODAY.plusDays(1))).isTrue();

        assertThat(statusOf(old)).isEqualTo("EXPIRED");
        assertThat(statusOf(next)).isEqualTo("ACTIVE");
        List<Object> expected = List.of(
                new MembershipEnded(ha.memberId(), old, TODAY, true),
                new MembershipActivated(ha.memberId(), next, TODAY.plusDays(1), TODAY.plusDays(30)));
        assertThat(events.all()).containsExactlyElementsOf(expected);

        assertThat(memberships.membersToRollOver(TODAY.plusDays(1))).isEmpty();
        assertThat(memberships.rollOver(ha.memberId(), TODAY.plusDays(1))).as("chạy lại").isFalse();
        assertThat(events.all()).hasSize(2);
    }

    @Test
    void tatMayNhieuNgayCaHaiGoiDeuHetHan() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(7, 500_000, 0);
        long old = membership(ha, packageId, "ACTIVE", TODAY.minusDays(6), TODAY);
        long next = membership(ha, packageId, "UPCOMING", TODAY.plusDays(1), TODAY.plusDays(7));

        assertThat(memberships.rollOver(ha.memberId(), TODAY.plusDays(20))).isTrue();

        assertThat(statusOf(old)).isEqualTo("EXPIRED");
        assertThat(statusOf(next)).isEqualTo("EXPIRED");
        assertThat(events.all()).containsExactly(
                new MembershipEnded(ha.memberId(), old, TODAY, false),
                new MembershipEnded(ha.memberId(), next, TODAY.plusDays(7), false));
    }

    // --------------------------------------------------------- Quá hạn trả tiền

    @Test
    void quaHanThanhToanThiHuy() throws Exception {
        Person ha = member("ha");
        long id = idOf(register(ha, packageOf(30, 500_000, 0)));

        clock.set(TODAY + "T09:14:59");
        assertThat(memberships.membersWithOverduePayment()).isEmpty();
        assertThat(memberships.cancelOverduePayment(ha.memberId())).isFalse();
        clock.set(TODAY + "T09:15:00");
        assertThat(memberships.membersWithOverduePayment()).containsExactly(ha.memberId());
        assertThat(memberships.cancelOverduePayment(ha.memberId())).isTrue();

        assertThat(statusOf(id)).isEqualTo("CANCELLED");
        assertThat(memberships.cancelOverduePayment(ha.memberId())).isFalse();
    }

    // --------------------------------------------------------------- Cùng lúc

    /** Thanh toán, đăng ký và chuyển ngày cùng khóa {@code member} trước nên chạy lần lượt, không khóa chéo. */
    @RepeatedTest(10)
    void dangKyKichHoatChuyenNgayCungLuc() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        long old = membership(ha, packageId, "ACTIVE", TODAY.minusDays(30), TODAY.minusDays(1));
        long pending = membership(ha, packageId, "PENDING_PAYMENT", TODAY, TODAY.plusDays(29));

        List<Object> results = together(
                () -> activate(pending),
                () -> memberships.rollOver(ha.memberId(), TODAY),
                () -> register(ha, packageId).andReturn().getResponse().getStatus());

        assertThat(results.get(0)).isEqualTo(true);
        assertThat(results.get(2)).isIn(201, 409);
        assertThat(statusOf(old)).isEqualTo("EXPIRED");
        assertThat(statusOf(pending)).isEqualTo("ACTIVE");
        assertThat(datesOf(pending)).containsExactly(TODAY, TODAY.plusDays(29));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM membership", Integer.class))
                .isEqualTo(results.get(2).equals(201) ? 3 : 2);
    }

    @RepeatedTest(10)
    void huyVaKichHoatCungLucChiMotBenThanhCong() throws Exception {
        Person ha = member("ha");
        long id = idOf(register(ha, packageOf(30, 500_000, 0)));

        List<Object> results = together(
                () -> activate(id), () -> cancel(ha, id).andReturn().getResponse().getStatus());

        if (results.get(0).equals(true)) {
            assertThat(results.get(1)).isEqualTo(409);
            assertThat(statusOf(id)).isEqualTo("ACTIVE");
        } else {
            assertThat(results.get(1)).isEqualTo(200);
            assertThat(statusOf(id)).isEqualTo("CANCELLED");
        }
    }

    /**
     * Thứ tự khóa ở 01 mục 9: mọi thao tác phải chờ ở dòng {@code member} khi chưa giữ dòng {@code membership} nào. Giữ
     * {@code member}, đợi tới khi CSDL báo thao tác đang chờ khóa, rồi khóa thử {@code membership}: có ai giữ trước là lỗi.
     */
    @ParameterizedTest
    @EnumSource(Operation.class)
    void khoaMemberTruocRoiMoiKhoaMembership(Operation operation) throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        membership(ha, packageId, "ACTIVE", TODAY.minusDays(30), TODAY.minusDays(1));
        long pending = membership(ha, packageId, "PENDING_PAYMENT", TODAY, TODAY.plusDays(29));
        clock.set(TODAY + "T09:20:00");
        ExecutorService other = Executors.newSingleThreadExecutor();
        try {
            Future<?> running = transaction.execute(status -> {
                jdbc.queryForList("SELECT id FROM member WHERE id = ? FOR UPDATE", ha.memberId());
                Future<?> started = other.submit(() -> switch (operation) {
                    case REGISTER -> register(ha, packageId);
                    case ACTIVATE -> activate(pending);
                    case CANCEL -> cancel(ha, pending);
                    case ROLL_OVER -> memberships.rollOver(ha.memberId(), TODAY);
                    case CANCEL_OVERDUE -> memberships.cancelOverduePayment(ha.memberId());
                });
                // Awaitility hỏi từ luồng khác nên không nằm trong transaction đang giữ khóa.
                await().atMost(Duration.ofSeconds(10)).until(() -> jdbc.queryForObject("""
                        SELECT count(*) FROM pg_stat_activity
                        WHERE datname = current_database() AND wait_event_type = 'Lock'""", Integer.class) == 1);
                assertThat(jdbc.queryForList(
                        "SELECT id FROM membership WHERE member_id = ? FOR UPDATE NOWAIT", ha.memberId())).hasSize(2);
                return started;
            });
            running.get(10, TimeUnit.SECONDS);
        } finally {
            other.shutdownNow();
        }
    }

    private enum Operation {
        REGISTER, ACTIVATE, CANCEL, ROLL_OVER, CANCEL_OVERDUE
    }

    /** Như T1-03 sẽ gọi: trong transaction của thanh toán. */
    private boolean activate(long membershipId) {
        return transaction.execute(status -> memberships.activatePaid(membershipId));
    }
}

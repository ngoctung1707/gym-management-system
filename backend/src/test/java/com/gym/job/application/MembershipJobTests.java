package com.gym.job.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.job.domain.JobStatus;
import com.gym.membership.MembershipTestSupport;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** UC-PKG-08, phần trạng thái gói. */
class MembershipJobTests extends MembershipTestSupport {

    private static final LocalDate TOMORROW = TODAY.plusDays(1);

    @Autowired
    private JobRunner runner;

    @Test
    void chuyenNgayChoMoiHoiVienVaChayLaiNhuMotLan() throws Exception {
        long packageId = packageOf(30, 500_000, 0);
        Person ha = member("ha");
        Person minh = member("minh");
        long ended = membership(ha, packageId, "ACTIVE", TODAY.minusDays(29), TODAY);
        long next = membership(ha, packageId, "UPCOMING", TOMORROW, TODAY.plusDays(30));
        long running = membership(minh, packageId, "ACTIVE", TODAY, TODAY.plusDays(29));

        assertThat(run("membershipRollover", TOMORROW)).satisfies(view -> {
            assertThat(view.status()).isEqualTo(JobStatus.SUCCEEDED);
            assertThat(view.processedCount()).isOne();
        });
        assertThat(statusOf(ended)).isEqualTo("EXPIRED");
        assertThat(statusOf(next)).isEqualTo("ACTIVE");
        assertThat(statusOf(running)).isEqualTo("ACTIVE");

        assertThat(run("membershipRollover", TOMORROW).processedCount()).isZero();
        assertThat(events.all()).hasSize(2);
    }

    /** Lỗi ở một người: người đó giữ nguyên để lần sau làm lại, người khác vẫn xong. */
    @Test
    void loiMotNguoiKhongChanNguoiKhac() throws Exception {
        long packageId = packageOf(30, 500_000, 0);
        Person ha = member("ha");
        Person minh = member("minh");
        long first = membership(ha, packageId, "ACTIVE", TODAY.minusDays(29), TODAY);
        long second = membership(minh, packageId, "ACTIVE", TODAY.minusDays(29), TODAY);
        events.failFor(ha.memberId());

        assertThat(run("membershipRollover", TOMORROW)).satisfies(view -> {
            assertThat(view.processedCount()).isOne();
            assertThat(view.failedCount()).isOne();
        });
        assertThat(statusOf(first)).isEqualTo("ACTIVE");
        assertThat(statusOf(second)).isEqualTo("EXPIRED");

        events.reset();
        assertThat(run("membershipRollover", TOMORROW).processedCount()).isOne();
        assertThat(statusOf(first)).isEqualTo("EXPIRED");
    }

    /** Hạn thanh toán theo giờ hiện tại, ngày nghiệp vụ truyền vào không có tác dụng. */
    @Test
    void huyGoiQuaHanTheoGioHienTai() throws Exception {
        long id = idOf(register(member("ha"), packageOf(30, 500_000, 0)));

        assertThat(run("expirePendingPayments", TODAY.plusDays(5)).processedCount()).isZero();
        assertThat(statusOf(id)).isEqualTo("PENDING_PAYMENT");

        clock.set(TODAY + "T09:15:00");
        assertThat(run("expirePendingPayments", TODAY.minusDays(5)).processedCount()).isOne();
        assertThat(statusOf(id)).isEqualTo("CANCELLED");
    }

    private JobRunView run(String job, LocalDate businessDate) {
        return runner.runOnDemand(job, businessDate);
    }
}

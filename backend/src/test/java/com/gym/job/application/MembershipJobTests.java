package com.gym.job.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.job.domain.JobStatus;
import com.gym.membership.MembershipTestSupport;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** UC-PKG-08, phần trạng thái gói và phân công PT. */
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

    @Test
    void goiHetHanThiPhanCongKetThucCungNgay() throws Exception {
        long packageId = packageOf(30, 500_000, 8);
        long minh = trainer("minh", 20);
        Person ha = member("ha");
        Person an = member("an");
        long ending = assignment(ha, minh, membership(ha, packageId, "ACTIVE", TODAY.minusDays(29), TODAY));
        long running = assignment(an, minh, membership(an, packageId, "ACTIVE", TODAY, TODAY.plusDays(29)));

        assertThat(run("membershipRollover", TOMORROW).processedCount()).isOne();

        assertThat(assignmentStatus(ending)).isEqualTo("ENDED");
        assertThat(jdbc.queryForObject("SELECT end_date FROM trainer_assignment WHERE id = ?", LocalDate.class, ending))
                .isEqualTo(TODAY);
        assertThat(assignmentStatus(running)).isEqualTo("ACTIVE");
        assertThat(run("membershipRollover", TOMORROW).processedCount()).isZero();
    }

    /** Gói đã {@code EXPIRED} từ trước nên không còn sự kiện nào được phát. */
    @Test
    void phanCongQuaHanKhongCoSuKienVanDuocDong() throws Exception {
        long minh = trainer("minh", 20);
        Person ha = member("ha");
        long old = assignment(ha, minh,
                membership(ha, packageOf(30, 500_000, 8), "EXPIRED", TODAY.minusDays(40), TODAY.minusDays(11)));

        assertThat(run("membershipRollover", TODAY).processedCount()).isOne();
        assertThat(assignmentStatus(old)).isEqualTo("ENDED");
    }

    /** Bước chuyển gói lỗi ở một người: bước đóng phân công vẫn chạy cho mọi người, người lỗi chỉ đếm một lần. */
    @Test
    void loiChuyenGoiKhongBoQuaBuocDongPhanCong() throws Exception {
        long packageId = packageOf(30, 500_000, 8);
        long minh = trainer("minh", 20);
        Person ha = member("ha");
        Person an = member("an");
        long failing = membership(ha, packageId, "ACTIVE", TODAY.minusDays(29), TODAY);
        long haAssignment = assignment(ha, minh, failing);
        long anAssignment = assignment(an, minh, membership(an, packageId, "EXPIRED", TODAY.minusDays(29), TODAY));
        events.failFor(ha.memberId());

        assertThat(run("membershipRollover", TOMORROW).failedCount()).isOne();

        assertThat(statusOf(failing)).isEqualTo("ACTIVE");
        assertThat(assignmentStatus(haAssignment)).isEqualTo("ENDED");
        assertThat(assignmentStatus(anAssignment)).isEqualTo("ENDED");
    }

    @Test
    void nguoiLoiOCaHaiBuocChiDemMotLan() {
        JobResult both = new JobResult(2, List.of(1L, 2L)).and(new JobResult(3, List.of(2L, 3L)));

        assertThat(both).isEqualTo(new JobResult(5, List.of(1L, 2L, 3L)));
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

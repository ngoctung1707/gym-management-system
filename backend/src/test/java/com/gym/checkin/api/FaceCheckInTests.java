package com.gym.checkin.api;

import static com.gym.profile.FakeFaceService.blurry;
import static com.gym.profile.FakeFaceService.face;
import static com.gym.profile.FakeFaceService.noFace;
import static com.gym.profile.FakeFaceService.notAnImage;
import static com.gym.profile.FakeFaceService.suspicious;
import static com.gym.profile.FakeFaceService.twoFaces;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.checkin.FaceTestSupport;
import com.gym.checkin.RejectionReason;
import com.gym.membership.MembershipApi;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.ResultActions;

/** Check-in tại Kiosk bằng khuôn mặt (UC-CHK-01, UC-CHK-03). */
@ExtendWith(OutputCaptureExtension.class)
class FaceCheckInTests extends FaceTestSupport {

    @Autowired
    private MembershipApi memberships;

    private long kioskId;

    @BeforeEach
    void createKiosk() {
        kioskId = kiosk();
    }

    @Test
    void dungNguoiCoGoiThiVaoDuoc() throws Exception {
        Person an = enrolled("an");
        enrolled("binh");
        long membershipId = activeMembership(an, 12);

        scan(face("an", 0.8)).andExpect(status().isOk())
                .andExpect(jsonPath("$.alreadyCheckedIn").value(false))
                .andExpect(jsonPath("$.checkedInAt").value("2030-03-04T02:00:00Z"))
                .andExpect(jsonPath("$.memberName").value(TestAccounts.FULL_NAME))
                .andExpect(jsonPath("$.packageName").value(PACKAGE_NAME))
                .andExpect(jsonPath("$.membershipEndDate").value("2030-03-16"))
                .andExpect(jsonPath("$.daysLeft").value(12))
                .andExpect(jsonPath("$.todaySession").value((Object) null));

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM check_in");
        assertThat(row)
                .containsEntry("member_id", an.memberId())
                .containsEntry("membership_id", membershipId)
                .containsEntry("method", "FACE")
                .containsEntry("kiosk_device_id", kioskId)
                .containsEntry("business_date", java.sql.Date.valueOf(TODAY));
        assertThat((Float) row.get("similarity")).isCloseTo(0.8f, org.assertj.core.data.Offset.offset(0.001f));
        assertThat(count("check_in_rejection")).isZero();
    }

    @Test
    void ngayCuoiCungCuaGoiVanVaoDuoc() throws Exception {
        activeMembership(enrolled("an"), 0);

        scan(face("an")).andExpect(status().isOk()).andExpect(jsonPath("$.daysLeft").value(0));
    }

    /** Ngưỡng 0,45. */
    @Test
    void ngayTrenVaDuoiNguong(CapturedOutput output) throws Exception {
        activeMembership(enrolled("an"), 10);

        refused(scan(face("an", 0.449)), 422, "NOT_RECOGNIZED");
        assertThat(rejections()).containsExactly("null NOT_RECOGNIZED");
        assertThat(output).contains("độ tương đồng cao nhất 0.449");
        scan(face("an", 0.451)).andExpect(status().isOk());
    }

    @Test
    void nguoiLaVaChuaAiDangKy() throws Exception {
        refused(scan(face("la")), 422, "NOT_RECOGNIZED");
        enrolled("an");
        refused(scan(face("la")), 422, "NOT_RECOGNIZED");

        assertThat(rejections()).containsExactly("null NOT_RECOGNIZED", "null NOT_RECOGNIZED");
    }

    /** Vector của hai mô hình không so được với nhau. */
    @Test
    void doiMoHinhThiPhaiDangKyLai() throws Exception {
        activeMembership(enrolled("an"), 10);
        faceService.useModel("mo-hinh-khac");

        refused(scan(face("an")), 422, "NOT_RECOGNIZED");
    }

    @Test
    void anhMoVanDuocSoKhop() throws Exception {
        activeMembership(enrolled("an"), 10);

        scan(blurry("an")).andExpect(status().isOk());
    }

    @Test
    void anhKhongDungDuocThiKhongGhiNhatKy() throws Exception {
        refused(scan(noFace()), 422, "FACE_NOT_DETECTED").andExpect(jsonPath("$.meta.faceCount").value(0));
        refused(scan(twoFaces()), 422, "FACE_NOT_DETECTED").andExpect(jsonPath("$.meta.faceCount").value(2));
        refused(scan(notAnImage()), 422, "FILE_INVALID");
        refused(scan(new byte[0]), 422, "FILE_INVALID");
        faceService.goDown();
        refused(scan(face("an")), 503, "FACE_SERVICE_UNAVAILABLE");

        assertThat(count("check_in_rejection")).isZero();
    }

    /** Mô hình hiện tại không chấm điểm này; có điểm thì phải chặn. */
    @Test
    void nghiGiaMao() throws Exception {
        activeMembership(enrolled("an"), 10);

        refused(scan(suspicious("an")), 422, "SPOOF_SUSPECTED");

        assertThat(rejections()).containsExactly("null SPOOF_SUSPECTED");
        assertThat(count("check_in")).isZero();
    }

    /** BR-07: trong 120 phút là quét lặp, sau đó là lượt mới. */
    @Test
    void quetLapTrongKhoangChongLap() throws Exception {
        activeMembership(enrolled("an"), 10);
        scan(face("an")).andExpect(status().isOk());

        clock.set(TODAY + "T10:59:59");
        scan(face("an")).andExpect(status().isOk())
                .andExpect(jsonPath("$.alreadyCheckedIn").value(true))
                .andExpect(jsonPath("$.checkedInAt").value("2030-03-04T02:00:00Z"));
        assertThat(count("check_in")).isEqualTo(1);

        clock.set(TODAY + "T11:01:00");
        scan(face("an")).andExpect(status().isOk()).andExpect(jsonPath("$.alreadyCheckedIn").value(false));
        assertThat(count("check_in")).isEqualTo(2);
    }

    @Test
    void khoangChongLapDocTuCauHinh() throws Exception {
        activeMembership(enrolled("an"), 10);
        jdbc.update("UPDATE system_setting SET value = '10' WHERE key = 'checkin.dedup_minutes'");
        scan(face("an")).andExpect(status().isOk());
        clock.set(TODAY + "T09:11:00");

        scan(face("an")).andExpect(jsonPath("$.alreadyCheckedIn").value(false));
    }

    @Test
    void gioGiaLapLuiLaiThiLuotTuongLaiKhongChan() throws Exception {
        activeMembership(enrolled("an"), 10);
        scan(face("an")).andExpect(status().isOk());
        clock.set(TODAY + "T08:30:00");

        scan(face("an")).andExpect(status().isOk()).andExpect(jsonPath("$.alreadyCheckedIn").value(false));
    }

    @Test
    void haiLuotQuetCungLucChiGhiMot() throws Exception {
        activeMembership(enrolled("an"), 10);

        List<Integer> statuses = together(
                () -> scan(face("an")).andReturn().getResponse().getStatus(),
                () -> scan(face("an")).andReturn().getResponse().getStatus(),
                () -> scan(face("an")).andReturn().getResponse().getStatus());

        assertThat(statuses).containsOnly(200);
        assertThat(count("check_in")).isEqualTo(1);
    }

    @Test
    void khongCoGoi() throws Exception {
        Person an = enrolled("an");
        refused(scan(face("an")), 422, "NO_MEMBERSHIP");
        long packageId = packageOf(30, 500_000, 0);
        membership(an, packageId, "PENDING_PAYMENT", TODAY, TODAY.plusDays(29));
        membership(an, packageId, "CANCELLED", TODAY, TODAY.plusDays(29));
        refused(scan(face("an")), 422, "NO_MEMBERSHIP");

        String row = an.memberId() + " NO_MEMBERSHIP";
        assertThat(rejections()).containsExactly(row, row);
    }

    @Test
    void goiDaHetHan() throws Exception {
        Person an = enrolled("an");
        membership(an, packageOf(30, 500_000, 0), "EXPIRED", TODAY.minusDays(30), TODAY.minusDays(1));

        refused(scan(face("an")), 422, "MEMBERSHIP_EXPIRED");

        assertThat(rejections()).containsExactly(an.memberId() + " MEMBERSHIP_EXPIRED");
    }

    @Test
    void goiDangBaoLuuHoacChuaBatDau() throws Exception {
        Person an = enrolled("an");
        Person binh = enrolled("binh");
        long packageId = packageOf(30, 500_000, 0);
        membership(an, packageId, "EXPIRED", TODAY.minusDays(60), TODAY.minusDays(31));
        membership(an, packageId, "PAUSED", TODAY.minusDays(5), TODAY.plusDays(20));
        membership(an, packageId, "UPCOMING", TODAY.plusDays(21), TODAY.plusDays(50));
        membership(binh, packageId, "EXPIRED", TODAY.minusDays(60), TODAY.minusDays(31));
        membership(binh, packageId, "UPCOMING", TODAY.plusDays(1), TODAY.plusDays(30));

        refused(scan(face("an")), 422, "MEMBERSHIP_PAUSED");
        refused(scan(face("binh")), 422, "MEMBERSHIP_UPCOMING");

        assertThat(rejections()).containsExactly(
                an.memberId() + " MEMBERSHIP_PAUSED", binh.memberId() + " MEMBERSHIP_UPCOMING");
    }

    @Test
    void taiKhoanBiKhoa() throws Exception {
        Person an = enrolled("an");
        activeMembership(an, 10);
        lockAccount("an");

        refused(scan(face("an")), 403, "ACCOUNT_LOCKED");

        assertThat(rejections()).containsExactly(an.memberId() + " ACCOUNT_LOCKED");
        assertThat(count("check_in")).isZero();
    }

    /** BR-49: hội viên 16–17 tuổi không đăng nhập được nhưng vẫn vào phòng tập. */
    @Test
    void taiKhoanKhongCoQuyenDangNhapVanVaoDuoc() throws Exception {
        Person an = enrolled("an");
        activeMembership(an, 10);
        jdbc.update("UPDATE app_user SET status = 'NO_LOGIN', password_hash = NULL WHERE id = ?", an.userId());

        scan(face("an")).andExpect(status().isOk());
    }

    @Test
    void goiQuaNgayCuoiMaTacVuChuaChay() throws Exception {
        Person an = enrolled("an");
        long membershipId = activeMembership(an, -1);

        refused(scan(face("an")), 422, "MEMBERSHIP_EXPIRED");

        // Bước chuyển ngày phải được lưu dù lượt check-in bị từ chối.
        assertThat(statusOf(membershipId)).isEqualTo("EXPIRED");
        assertThat(rejections()).containsExactly(an.memberId() + " MEMBERSHIP_EXPIRED");
    }

    @Test
    void goiNoiTiepToiNgayMaTacVuChuaChay() throws Exception {
        Person an = enrolled("an");
        long old = activeMembership(an, -1);
        long next = membership(an, packageOf(30, 500_000, 0), "UPCOMING", TODAY, TODAY.plusDays(29));

        scan(face("an")).andExpect(status().isOk());

        assertThat(statusOf(old)).isEqualTo("EXPIRED");
        assertThat(statusOf(next)).isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject("SELECT membership_id FROM check_in", Long.class)).isEqualTo(next);
    }

    @Test
    void checkInCungLucVoiChuyenNgay() throws Exception {
        Person an = enrolled("an");
        long old = activeMembership(an, -1);
        long next = membership(an, packageOf(30, 500_000, 0), "UPCOMING", TODAY, TODAY.plusDays(29));

        List<Object> results = together(
                () -> scan(face("an")).andReturn().getResponse().getStatus(),
                () -> memberships.rollOver(an.memberId(), TODAY));

        assertThat(results.getFirst()).isEqualTo(200);
        assertThat(statusOf(old)).isEqualTo("EXPIRED");
        assertThat(statusOf(next)).isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject("SELECT membership_id FROM check_in", Long.class)).isEqualTo(next);
    }

    @ParameterizedTest
    @EnumSource(RejectionReason.class)
    void moiLyDoCoMaLoiCungTen(RejectionReason reason) {
        assertThat(reason.errorCode().name()).isEqualTo(reason.name());
    }

    @Test
    void trangThaiKiosk() throws Exception {
        kioskStatus().andExpect(status().isOk())
                .andExpect(jsonPath("$.gymName").value("SBL Fitness"))
                .andExpect(jsonPath("$.openTime").value("05:30"))
                .andExpect(jsonPath("$.closeTime").value("22:00"))
                .andExpect(jsonPath("$.isOpenToday").value(true))
                .andExpect(jsonPath("$.faceServiceUp").value(true))
                .andExpect(jsonPath("$.maxFaceAttempts").value(3))
                .andExpect(jsonPath("$.serverTime").value("2030-03-04T02:00:00Z"));

        jdbc.update("INSERT INTO gym_closure(closed_on, reason) VALUES (?, 'Nghỉ thử')", TODAY);
        faceService.goDown();
        try {
            kioskStatus().andExpect(status().isOk())
                    .andExpect(jsonPath("$.isOpenToday").value(false))
                    .andExpect(jsonPath("$.faceServiceUp").value(false));
        } finally {
            jdbc.update("DELETE FROM gym_closure WHERE closed_on = ?", TODAY);
        }
    }

    private ResultActions kioskStatus() throws Exception {
        return mockMvc.perform(get("/api/kiosk/status").header("X-Kiosk-Key", KIOSK_KEY));
    }

    private static ResultActions refused(ResultActions result, int status, String code) throws Exception {
        return result.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
    }

    /** {@code <member_id> <lý do>} theo thứ tự ghi; mọi dòng phải có thiết bị và cách check-in. */
    private List<String> rejections() {
        return jdbc.queryForList("""
                SELECT coalesce(member_id::text, 'null') || ' ' || reason_code FROM check_in_rejection
                WHERE kiosk_device_id = ? AND method = 'FACE' ORDER BY id""", String.class, kioskId);
    }
}

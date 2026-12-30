package com.gym.profile.api;

import static com.gym.profile.FakeFaceService.blurry;
import static com.gym.profile.FakeFaceService.face;
import static com.gym.profile.FakeFaceService.noFace;
import static com.gym.profile.FakeFaceService.notAnImage;
import static com.gym.profile.FakeFaceService.twoFaces;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.checkin.FaceTestSupport;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

/** Đăng ký khuôn mặt (UC-AUTH-07). */
class FaceEnrollmentTests extends FaceTestSupport {

    @Test
    void dangKyLuuBaMauVaMotBanDongY() throws Exception {
        Person an = member("an");
        faceStatus(an).andExpect(status().isOk())
                .andExpect(jsonPath("$.enrolled").value(false))
                .andExpect(jsonPath("$.enrolledAt").value((Object) null))
                .andExpect(jsonPath("$.sampleCount").value(0));

        enroll(an, faces("an"), "true")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.enrolled").value(true))
                .andExpect(jsonPath("$.enrolledAt").value("2030-03-04T02:00:00Z"))
                .andExpect(jsonPath("$.sampleCount").value(3))
                .andExpect(jsonPath("$.length()").value(3));

        assertThat(jdbc.queryForList("SELECT sample_no FROM face_data WHERE member_id = ? ORDER BY 1", Integer.class,
                an.memberId())).containsExactly(1, 2, 3);
        assertThat(jdbc.queryForMap("""
                SELECT type, granted_by, doc_version, granted_at = '2030-03-04T09:00+07'::timestamptz AS on_time, revoked_at
                FROM consent_record WHERE member_id = ?""", an.memberId()))
                .containsEntry("type", "BIOMETRIC")
                .containsEntry("granted_by", "MEMBER")
                .containsEntry("doc_version", "2026-12")
                .containsEntry("on_time", true)
                .containsEntry("revoked_at", null);
        faceStatus(an).andExpect(jsonPath("$.enrolled").value(true));
    }

    @Test
    void chuaDongYThiKhongGoiFaceService() throws Exception {
        Person an = member("an");
        faceService.duringRequest(() -> {
            throw new AssertionError("Không được gửi ảnh khi chưa đồng ý");
        });

        enroll(an, faces("an"), "false").andExpect(status().is(422)).andExpect(code("CONSENT_REQUIRED"));

        assertNothingStored();
    }

    @Test
    void thieuDongYHoacSaiSoAnh() throws Exception {
        Person an = member("an");

        enroll(an, faces("an"), null).andExpect(status().is(400)).andExpect(code("VALIDATION_FAILED"));
        enroll(an, List.of(face("an"), face("an")), "true")
                .andExpect(status().is(400)).andExpect(code("VALIDATION_FAILED"));
        enroll(an, Collections.nCopies(4, face("an")), "true")
                .andExpect(status().is(400)).andExpect(code("VALIDATION_FAILED"));
        enroll(an, List.of(), "true").andExpect(status().is(400)).andExpect(code("VALIDATION_FAILED"));

        assertNothingStored();
    }

    @Test
    void motAnhHongThiCaLuotBiTuChoi() throws Exception {
        Person an = member("an");

        enrollWithThird(an, noFace(), "FACE_NOT_DETECTED").andExpect(jsonPath("$.meta.faceCount").value(0));
        enrollWithThird(an, twoFaces(), "FACE_NOT_DETECTED").andExpect(jsonPath("$.meta.faceCount").value(2));
        enrollWithThird(an, notAnImage(), "FILE_INVALID");
        enrollWithThird(an, new byte[0], "FILE_INVALID");
        enrollWithThird(an, blurry("an"), "FACE_LOW_QUALITY");
        enrollWithThird(an, face("binh"), "FACE_MISMATCH");

        assertNothingStored();
    }

    @Test
    void dangKyLaiThayDuLieuCuVaDongBanDongYCu() throws Exception {
        Person an = enrolled("an");
        clock.set("2030-03-05T10:00:00");

        enroll(an, faces("an-toc-moi"), "true").andExpect(status().isCreated())
                .andExpect(jsonPath("$.sampleCount").value(3))
                .andExpect(jsonPath("$.enrolledAt").value("2030-03-05T03:00:00Z"));

        assertThat(count("face_data")).isEqualTo(3);
        assertThat(jdbc.queryForList(
                "SELECT revoked_at = '2030-03-05T10:00+07'::timestamptz FROM consent_record ORDER BY id", Boolean.class))
                .containsExactly(true, null);
    }

    @Test
    void faceServiceHongThiDuLieuCuConNguyen() throws Exception {
        Person an = enrolled("an");
        faceService.goDown();

        enroll(an, faces("an"), "true").andExpect(status().is(503)).andExpect(code("FACE_SERVICE_UNAVAILABLE"));

        assertThat(count("face_data")).isEqualTo(3);
        assertThat(jdbc.queryForList("SELECT revoked_at FROM consent_record")).containsExactly(
                Collections.singletonMap("revoked_at", null));
    }

    @Test
    void khuonMatDaCoOTaiKhoanKhac() throws Exception {
        Person an = enrolled("an");
        Person binh = member("binh");

        // Chỉ ảnh thứ ba trùng đủ ngưỡng: phải so cả ba.
        enroll(binh, List.of(face("an", 0.4), face("an", 0.4), face("an", 0.46)), "true")
                .andExpect(status().is(409))
                .andExpect(code("FACE_ALREADY_REGISTERED"))
                .andExpect(jsonPath("$.meta").doesNotExist())
                .andExpect(content().string(not(containsString("otherMemberId"))));

        assertThat(count("face_data")).isEqualTo(3);
        assertThat(count("consent_record")).isEqualTo(1);
        Map<String, Object> audit = jdbc.queryForMap("""
                SELECT actor_id, target_id, detail::text AS detail FROM audit_log
                WHERE action = 'FACE_DUPLICATE_REJECTED'""");
        assertThat(audit)
                .containsEntry("actor_id", binh.userId())
                .containsEntry("target_id", binh.memberId())
                .containsEntry("detail", "{\"otherMemberId\": " + an.memberId() + "}");
    }

    @Test
    void duoiNguongThiKhongPhaiCungMotNguoi() throws Exception {
        enrolled("an");
        Person binh = member("binh");

        enroll(binh, Collections.nCopies(3, face("an", 0.44)), "true").andExpect(status().isCreated());

        assertThat(count("face_data")).isEqualTo(6);
    }

    @Test
    void haiNguoiDangKyCungKhuonMatCungLuc() throws Exception {
        Person an = member("an");
        Person binh = member("binh");

        List<Integer> statuses = together(
                () -> enroll(an, faces("chung"), "true").andReturn().getResponse().getStatus(),
                () -> enroll(binh, faces("chung"), "true").andReturn().getResponse().getStatus());

        assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        assertThat(count("face_data")).isEqualTo(3);
    }

    @Test
    void motNguoiGuiHaiLanCungLuc() throws Exception {
        Person an = member("an");

        List<Integer> statuses = together(
                () -> enroll(an, faces("an"), "true").andReturn().getResponse().getStatus(),
                () -> enroll(an, faces("an"), "true").andReturn().getResponse().getStatus());

        assertThat(statuses).containsExactly(201, 201);
        assertThat(count("face_data")).isEqualTo(3);
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM consent_record WHERE revoked_at IS NULL", Integer.class)).isEqualTo(1);
    }

    @Test
    void chiHoiVienDungDuoc() throws Exception {
        String admin = admin();
        mockMvc.perform(get("/api/me/face-data").header("Authorization", admin)).andExpect(status().is(403));
        enrollAs(admin, faces("an"), "true").andExpect(status().is(403));
        mockMvc.perform(get("/api/me/face-data")).andExpect(status().is(401));
    }

    /** Câu lệnh Admin chạy tay cho tới khi có T2-12: lấy nguyên văn từ README. */
    @Test
    void cauLenhXoaTrongReadme() throws Exception {
        Person an = enrolled("an");
        Person binh = enrolled("binh");
        Matcher block = Pattern.compile("```sql\\R(.*?)```", Pattern.DOTALL)
                .matcher(Files.readString(Path.of("../README.md")));
        assertThat(block.find()).isTrue();
        String sql = block.group(1);
        assertThat(sql.strip()).startsWith("BEGIN;").endsWith("COMMIT;").contains("'HV0001'");

        jdbc.execute(sql.replace("HV0001", "T" + an.userId()));

        faceStatus(an).andExpect(jsonPath("$.enrolled").value(false));
        faceStatus(binh).andExpect(jsonPath("$.enrolled").value(true));
        assertThat(jdbc.queryForList(
                "SELECT revoked_at IS NOT NULL FROM consent_record WHERE member_id = ?", Boolean.class, an.memberId()))
                .containsExactly(true);
        assertThat(jdbc.queryForList(
                "SELECT revoked_at IS NOT NULL FROM consent_record WHERE member_id = ?", Boolean.class, binh.memberId()))
                .containsExactly(false);
    }

    private ResultActions enrollWithThird(Person person, byte[] third, String code) throws Exception {
        return enroll(person, List.of(face("an"), face("an"), third), "true")
                .andExpect(status().is(422)).andExpect(code(code));
    }

    private ResultActions faceStatus(Person person) throws Exception {
        return mockMvc.perform(get("/api/me/face-data").header("Authorization", person.bearer()));
    }

    private void assertNothingStored() {
        assertThat(count("face_data")).isZero();
        assertThat(count("consent_record")).isZero();
    }

    private static List<byte[]> faces(String person) {
        return Collections.nCopies(3, face(person));
    }

    private static ResultMatcher code(String code) {
        return jsonPath("$.code").value(code);
    }
}

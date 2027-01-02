package com.gym.plan.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.plan.PlanReviewed;
import com.gym.plan.PlanTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.ResultActions;

/** UC-PLAN-07. Hà đang chờ PT Minh duyệt kế hoạch Toàn thân thứ Hai, Tư, Sáu. */
@Timeout(60)
@RecordApplicationEvents
@ExtendWith(OutputCaptureExtension.class)
class TrainerPlanApiTests extends PlanTestSupport {

    @Autowired
    private ApplicationEvents published;

    private Person ha;
    private long minhId;
    private String minh;
    private long planId;

    @BeforeEach
    void submitPlan() throws Exception {
        ha = readyMember("ha");
        minhId = withTrainer(ha);
        minh = accounts.bearer(mockMvc, "minh@gym.test");
        planId = submitted(ha);
    }

    // ------------------------------------------------------------- Xem

    @Test
    void danhSachGuiTruocDungTruoc() throws Exception {
        clock.set(TODAY + "T10:00:00");
        Person an = readyMember("an");
        assignment(an, minhId, membershipOf(an));
        long second = submitted(an);
        // Kế hoạch của Hà được tạo trước nhưng gửi lại sau
        jdbc.update("UPDATE workout_plan SET status_changed_at = status_changed_at + interval '2 hours' WHERE id = ?", planId);

        trainerGet(minh, "/plan-reviews").andExpect(status().isOk())
                .andExpect(jsonPath("$[*].planId", contains((int) second, (int) planId)))
                .andExpect(jsonPath("$[0].submittedAt").value("2030-03-04T03:00:00Z"))
                .andExpect(jsonPath("$[0].member.memberId").value(an.memberId()))
                .andExpect(jsonPath("$[0].member.fullName").isNotEmpty())
                .andExpect(jsonPath("$[0].goalName").value("Giảm mỡ"))
                .andExpect(jsonPath("$[0].sessionsPerWeek").value(3))
                .andExpect(jsonPath("$[0].warnings").isEmpty());
    }

    @Test
    void chiTietKemHoSoVaKetQuaKiemTra() throws Exception {
        save(ha, profile("injuredRegions", List.of("WRIST"))).andExpect(status().isOk());

        trainerGet(minh, "/workout-plans/" + planId).andExpect(status().isOk())
                .andExpect(jsonPath("$.plan.summary.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.plan.disclaimer").isNotEmpty())
                .andExpect(jsonPath("$.plan.sessions", hasSize(3)))
                .andExpect(jsonPath("$.plan.sessions[0].templateId").isNumber())
                .andExpect(jsonPath("$.splitId").value(split("FULL_BODY")))
                .andExpect(jsonPath("$.gender").value("FEMALE"))
                .andExpect(jsonPath("$.age").value(30))
                .andExpect(jsonPath("$.trainingProfile.injuredRegions[0]").value("WRIST"))
                .andExpect(jsonPath("$.assessment.bmi").value(22.0))
                .andExpect(jsonPath("$.assessment.disclaimer").isNotEmpty())
                .andExpect(jsonPath("$.lockedDays", contains(2, 4, 6, 7)))
                .andExpect(jsonPath("$.check.estimatedMinutes", hasSize(3)));
    }

    /** Hai màn không được lệch nhau. */
    @Test
    void canhBaoODanhSachGiongManDuyet() throws Exception {
        save(ha, profile("availableDays", List.of(1, 3))).andExpect(status().isOk());
        clock.set("2030-06-10T09:00:00");
        jdbc.update("UPDATE trainer_assignment SET end_date = '2030-12-31'");

        List<String> onDetail = JsonPath.read(body(trainerGet(minh, "/workout-plans/" + planId)), "$.check.issues[*].message");
        List<String> onList = JsonPath.read(body(trainerGet(minh, "/plan-reviews")), "$[0].warnings");

        assertThat(onList).isEqualTo(onDetail).containsExactly(
                "Buổi 3 rơi vào thứ Sáu, ngày nghỉ cố định của học viên", "Chỉ số cơ thể đã quá 90 ngày, nên đo lại");
    }

    // ------------------------------------------------------------- Quyền

    @Test
    void chiThayHocVienCuaMinh() throws Exception {
        trainer("lan", 20);
        String lan = accounts.bearer(mockMvc, "lan@gym.test");

        trainerGet(lan, "/plan-reviews").andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        assertNotFoundFor(lan);
        check(lan, ha.memberId(), editOf(minh, planId)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_ASSIGNED"));
        check(minh, 999_999, editOf(minh, planId)).andExpect(status().isForbidden());
        assertThat(planStatus(planId)).isEqualTo("PENDING_REVIEW");
    }

    /** Phân công đã hết hôm qua nhưng tác vụ chuyển ngày chưa chạy. */
    @Test
    void phanCongQuaNgayThiKhongConQuyen() throws Exception {
        jdbc.update("UPDATE trainer_assignment SET end_date = ?, start_date = ?", TODAY.minusDays(1), TODAY.minusDays(9));

        trainerGet(minh, "/plan-reviews").andExpect(jsonPath("$").isEmpty());
        assertNotFoundFor(minh);
    }

    @Test
    void hoiVienVaAdminKhongGoiDuoc() throws Exception {
        for (String bearer : List.of(ha.bearer(), admin())) {
            trainerGet(bearer, "/plan-reviews").andExpect(status().isForbidden());
            trainerGet(bearer, "/workout-plans/" + planId).andExpect(status().isForbidden());
            put(bearer, planId, editOf(minh, planId)).andExpect(status().isForbidden());
            check(bearer, ha.memberId(), editOf(minh, planId)).andExpect(status().isForbidden());
            approve(bearer, planId).andExpect(status().isForbidden());
            reject(bearer, planId, "Không hợp").andExpect(status().isForbidden());
        }
    }

    @Test
    void khongThayBanNhapChuaGui() throws Exception {
        long another = draft(ha);

        trainerGet(minh, "/workout-plans/" + another).andExpect(status().isNotFound());
        approve(minh, another).andExpect(status().isNotFound());
        // Bị bản nháp mới hơn thay, vẫn chưa từng gửi
        draft(ha);
        assertThat(planStatus(another)).isEqualTo("ARCHIVED");
        trainerGet(minh, "/workout-plans/" + another).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------- Sửa

    /** Ràng buộc trùng bài, trùng thứ tự kiểm tra từng câu lệnh. */
    @Test
    void daoThuTuBaiVaDoiNgayHaiBuoi() throws Exception {
        Map<String, Object> edit = editOf(minh, planId);
        Collections.reverse(exercisesIn(edit, 0));
        sessionsIn(edit).get(0).put("dayOfWeek", 3);
        sessionsIn(edit).get(1).put("dayOfWeek", 1);
        exercisesIn(edit, 2).getFirst().put("sets", 1);

        put(minh, planId, edit).andExpect(status().isOk())
                .andExpect(jsonPath("$.plan.sessions[0].dayOfWeek").value(3))
                .andExpect(jsonPath("$.check.canSave").value(true));

        assertThat(editOf(minh, planId)).isEqualTo(edit);
        assertThat(jdbc.queryForList("""
                SELECT e.order_in_session FROM workout_plan_exercise e JOIN workout_plan_session s ON s.id = e.plan_session_id
                WHERE s.plan_id = ? AND s.session_order = 1 ORDER BY 1""", Integer.class, planId))
                .hasSize(exercisesIn(edit, 0).size()).startsWith(1, 2, 3);
        assertThat(planStatus(planId)).isEqualTo("PENDING_REVIEW");
    }

    @Test
    void thayHetBaiVaTinhLaiThoiLuong() throws Exception {
        Map<String, Object> edit = editOf(minh, planId);
        List<Long> others = jdbc.queryForList("""
                SELECT id FROM exercise e WHERE status = 'PUBLISHED' AND measurement_type = 'REPS' AND impact_level = 'LOW'
                AND NOT per_side AND id NOT IN (SELECT exercise_id FROM workout_plan_exercise)
                ORDER BY id LIMIT 3""", Long.class);
        sessionsIn(edit).get(0).put("exercises", new ArrayList<>(others.stream().map(this::exercise).toList()));

        put(minh, planId, edit).andExpect(status().isOk())
                .andExpect(jsonPath("$.plan.sessions[0].exercises", hasSize(3)))
                // 5 phút + 3 × [1 phút + 3 × (40 + 60 giây)]
                .andExpect(jsonPath("$.plan.sessions[0].estimatedMinutes").value(23))
                .andExpect(jsonPath("$.check.estimatedMinutes[0]").value(23));
    }

    @Test
    void xepVaoNgayNghiCoDinhBiChan() throws Exception {
        Map<String, Object> edit = editOf(minh, planId);
        sessionsIn(edit).get(1).put("dayOfWeek", 4);

        check(minh, ha.memberId(), edit).andExpect(status().isOk())
                .andExpect(jsonPath("$.canSave").value(false))
                .andExpect(jsonPath("$.issues[0].severity").value("BLOCKING"))
                .andExpect(jsonPath("$.issues[0].code").value("REST_DAY_LOCKED"))
                .andExpect(jsonPath("$.issues[0].sessionOrder").value(2));
        refused(edit, "REST_DAY_LOCKED");
        assertThat(daysOf(planId)).containsExactly(1, 3, 5);
    }

    @Test
    void haiBuoiCungNhomCoLienNgayBiChan() throws Exception {
        save(ha, profile("availableDays", List.of(1, 2, 3, 5))).andExpect(status().isOk());
        Map<String, Object> edit = editOf(minh, planId);
        sessionsIn(edit).get(1).put("dayOfWeek", 2);

        refused(edit, "RECOVERY_CONFLICT");
    }

    @Test
    void giuBaiChongChiDinhPhaiCoLyDo(CapturedOutput log) throws Exception {
        submitWithShoulderInjury();
        Map<String, Object> edit = withShoulderExercise(null);
        refused(edit, "OVERRIDE_REASON_REQUIRED")
                .andExpect(jsonPath("$.meta.issues[*].code", hasItem("CONTRAINDICATED")))
                .andExpect(jsonPath("$.meta.issues[0].message", containsString("vai")));
        // Toàn dấu cách không phải là lý do
        refused(withShoulderExercise("   "), "OVERRIDE_REASON_REQUIRED");

        put(minh, planId, withShoulderExercise("Tập tạ nhẹ bí-mật-lý-do")).andExpect(status().isOk())
                .andExpect(jsonPath("$.check.canSave").value(true))
                .andExpect(jsonPath("$.check.issues[*].code", hasItem("CONTRAINDICATED")))
                .andExpect(jsonPath("$.plan.sessions[0].exercises[0].overrideReason").value("Tập tạ nhẹ bí-mật-lý-do"));
        assertThat(log).doesNotContain("bí-mật-lý-do");
    }

    @Test
    void lyDoThuaKhongDuocLuu() throws Exception {
        Map<String, Object> edit = editOf(minh, planId);
        exercisesIn(edit, 0).getFirst().put("overrideReason", "Không cần");

        put(minh, planId, edit).andExpect(status().isOk())
                .andExpect(jsonPath("$.plan.sessions[0].exercises[0].overrideReason").isEmpty());
    }

    @Test
    void duLieuSaiBaoTheoO() throws Exception {
        long timed = jdbc.queryForObject("""
                SELECT id FROM exercise WHERE status = 'PUBLISHED' AND measurement_type = 'DURATION' ORDER BY id LIMIT 1""",
                Long.class);
        long planExercise = JsonPath.<Number>read(editOf(minh, planId), "$.sessions[0].exercises[1].exerciseId").longValue();

        invalid("sessions[1].dayOfWeek", edit -> sessionsIn(edit).get(1).put("dayOfWeek", 1));
        invalid("sessions[0].dayOfWeek", edit -> sessionsIn(edit).get(0).put("dayOfWeek", 8));
        invalid("sessions[0].exercises", edit -> sessionsIn(edit).get(0).put("exercises", List.of()));
        invalid("sessions[0].exercises[1].exerciseId",
                edit -> exercisesIn(edit, 0).getFirst().put("exerciseId", planExercise));
        invalid("sessions[0].exercises[0].exerciseId", edit -> exercisesIn(edit, 0).getFirst().put("exerciseId", 999_999));
        invalid("sessions[0].exercises[0].sets", edit -> exercisesIn(edit, 0).set(0, exercise(timed)));
        invalid("sessions[0].exercises[0].sets", edit -> exercisesIn(edit, 0).getFirst().put("repMin", 99));
        invalid("sessions[0].exercises[0].sets", edit -> exercisesIn(edit, 0).getFirst().put("sets", 11));
        invalid("splitId", edit -> edit.put("splitId", split("UPPER_LOWER")));
        invalid("sessions", edit -> sessionsIn(edit).removeLast());
        check(minh, ha.memberId(), edited(edit -> sessionsIn(edit).getFirst().put("templateId", 999_999)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("sessions[0].templateId"));
    }

    @Test
    void khongConChoDuyetThiKhongSuaDuoc() throws Exception {
        Map<String, Object> edit = editOf(minh, planId);
        approve(minh, planId).andExpect(status().isOk());

        put(minh, planId, edit).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PLAN_NOT_EDITABLE"));
        // Vẫn xem được kế hoạch đang chạy
        trainerGet(minh, "/workout-plans/" + planId).andExpect(jsonPath("$.plan.summary.status").value("ACTIVE"));
    }

    // ------------------------------------------------------------- Duyệt

    @Test
    void duyetThiKeHoachMoiThayKeHoachCuTuNgayMai() throws Exception {
        approve(minh, planId).andExpect(status().isOk());
        assertThat(sessionsOf(planId)).containsExactly("2030-03-06 PLANNED", "2030-03-08 PLANNED");

        clock.set(TODAY + "T15:00:00");
        long next = submitted(ha);
        approve(minh, next).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.startDate").value("2030-03-05"))
                .andExpect(jsonPath("$.reviewerName").value("minh"))
                .andExpect(jsonPath("$.reviewedAt").value("2030-03-04T08:00:00Z"));

        assertThat(planStatus(planId)).isEqualTo("ARCHIVED");
        assertThat(sessionsOf(planId)).containsExactly("2030-03-06 SKIPPED", "2030-03-08 SKIPPED");
        assertThat(sessionsOf(next)).containsExactly("2030-03-06 PLANNED", "2030-03-08 PLANNED");
        assertThat(published.stream(PlanReviewed.class))
                .contains(new PlanReviewed(next, ha.memberId(), minhId, true, null));
        approve(minh, next).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLAN_NOT_PENDING_REVIEW"));
    }

    @Test
    void duyetHaiLanCungLucChiMotLanDuoc() throws Exception {
        assertThat(together(() -> body(approve(minh, planId)), () -> body(approve(minh, planId))))
                .filteredOn(body -> body.contains("PLAN_NOT_PENDING_REVIEW")).hasSize(1);
        assertThat(sessionsOf(planId)).hasSize(2);
    }

    @Test
    void nhanXetDiKemSuKienVaKhongVaoLog(CapturedOutput log) throws Exception {
        mockMvc.perform(post("/api/trainer/workout-plans/{id}/approve", planId).header("Authorization", minh)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\": \" Giảm tạ tuần đầu \"}"))
                .andExpect(status().isOk());

        assertThat(published.stream(PlanReviewed.class)).extracting(PlanReviewed::message).containsExactly("Giảm tạ tuần đầu");
        assertThat(log).doesNotContain("Giảm tạ tuần đầu");
    }

    /** Hội viên đổi hồ sơ sau khi gửi: kiểm tra lại theo hồ sơ hiện tại. */
    @Test
    void hoSoDoiSauKhiGuiThiKiemTraLaiLucDuyet() throws Exception {
        save(ha, profile("availableDays", List.of(1, 3, 6))).andExpect(status().isOk());
        refusedApproval("REST_DAY_LOCKED");

        Map<String, Object> edit = editOf(minh, planId);
        sessionsIn(edit).get(2).put("dayOfWeek", 6);
        put(minh, planId, edit).andExpect(status().isOk());

        // Đổi trình độ thì chỉ cảnh báo
        Map<String, Object> changed = profile("availableDays", List.of(1, 3, 6));
        changed.put("level", "INTERMEDIATE");
        save(ha, changed).andExpect(status().isOk());
        trainerGet(minh, "/workout-plans/" + planId)
                .andExpect(jsonPath("$.check.issues[0].code").value("PROFILE_CHANGED"));
        check(minh, ha.memberId(), edit).andExpect(jsonPath("$.issues[0].code").value("PROFILE_CHANGED"));
        approve(minh, planId).andExpect(status().isOk());
        assertThat(sessionsOf(planId)).containsExactly("2030-03-06 PLANNED", "2030-03-09 PLANNED");
    }

    @Test
    void dauThemHoacBaiBiAnThiChuaDuyetDuoc() throws Exception {
        put(minh, planId, withShoulderExercise(null)).andExpect(status().isOk());
        save(ha, profile("injuredRegions", List.of("SHOULDER"))).andExpect(status().isOk());
        refusedApproval("OVERRIDE_REASON_REQUIRED");

        save(ha, profile()).andExpect(status().isOk());
        long exerciseId = shoulderExercise();
        jdbc.update("UPDATE exercise SET status = 'ARCHIVED' WHERE id = ?", exerciseId);
        try {
            refusedApproval("EXERCISE_UNAVAILABLE");
        } finally {
            jdbc.update("UPDATE exercise SET status = 'PUBLISHED' WHERE id = ?", exerciseId);
        }
    }

    /** Không chặn được nữa vì đã có lý do, nên câu cảnh báo phải đổi để web biết mà dừng cho PT xem lại. */
    @Test
    void khaiThemVungDauThiCanhBaoCuaBaiDaCoLyDoDoiTheo() throws Exception {
        keepShoulderExercise();
        String message = "$.check.issues[?(@.code == 'CONTRAINDICATED')].message";
        List<String> before = JsonPath.read(body(trainerGet(minh, "/workout-plans/" + planId)), message);
        long exerciseId = shoulderExercise();
        String other = unusedRegion();
        jdbc.update("INSERT INTO exercise_contraindication(exercise_id, body_region) VALUES (?, ?)", exerciseId, other);
        try {
            save(ha, profile("injuredRegions", List.of("SHOULDER", other))).andExpect(status().isOk());

            String latest = body(trainerGet(minh, "/workout-plans/" + planId));
            assertThat(JsonPath.<Boolean>read(latest, "$.check.canSave")).isTrue();
            assertThat(JsonPath.<List<String>>read(latest, message)).hasSize(1).isNotEqualTo(before);
        } finally {
            jdbc.update("DELETE FROM exercise_contraindication WHERE exercise_id = ? AND body_region = ?", exerciseId, other);
        }
    }

    // ------------------------------------------------------------- Sau khi duyệt

    /** Hồ sơ đổi sau lần sửa cuối của PT, PT duyệt thẳng: cả ba mục phải được chụp lại. */
    @Test
    void duyetXongKhongBaoCanKeHoachMoi() throws Exception {
        keepShoulderExercise();
        Map<String, Object> latest = profile("injuredRegions", List.of("SHOULDER", unusedRegion()));
        latest.put("availableDays", List.of(1, 3, 5, 7));
        latest.put("maxSessionMinutes", 90);
        save(ha, latest).andExpect(status().isOk());

        approve(minh, planId).andExpect(status().isOk());

        assertThat(jdbc.queryForMap("""
                SELECT array_to_string(available_days, ',') AS days, max_session_minutes AS minutes,
                       cardinality(injured_regions) AS injured FROM workout_plan WHERE id = ?""", planId))
                .containsEntry("days", "1,3,5,7").containsEntry("minutes", 90).containsEntry("injured", 2);
        fetch(ha, "/api/me/training-profile").andExpect(jsonPath("$.planImpact").value("NONE"));
    }

    /** Bài PT giữ vì đau vai mà cũng hại vùng khác: khai thêm vùng đó thì phải báo. */
    @Test
    void chanThuongMoiVanBiTinhVoiBaiPtGiu() throws Exception {
        keepShoulderExercise();
        approve(minh, planId).andExpect(status().isOk());
        String other = unusedRegion();

        save(ha, profile("injuredRegions", List.of("SHOULDER", other)))
                .andExpect(jsonPath("$.planImpact").value("NONE"));
        long exerciseId = shoulderExercise();
        jdbc.update("INSERT INTO exercise_contraindication(exercise_id, body_region) VALUES (?, ?)", exerciseId, other);
        try {
            fetch(ha, "/api/me/training-profile").andExpect(jsonPath("$.planImpact").value("NEW_PLAN_NEEDED"));
        } finally {
            jdbc.update("DELETE FROM exercise_contraindication WHERE exercise_id = ? AND body_region = ?", exerciseId, other);
        }
    }

    // ------------------------------------------------------------- Trả lại

    @Test
    void traLaiKemLyDoThiKeHoachDangTapGiuNguyen(CapturedOutput log) throws Exception {
        approve(minh, planId).andExpect(status().isOk());
        long next = submitted(ha);

        reject(minh, next, "  Chỉ số đã cũ: em đo lại giúp anh  ").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"))
                .andExpect(jsonPath("$.rejectReason").value("Chỉ số đã cũ: em đo lại giúp anh"))
                .andExpect(jsonPath("$.reviewerName").value("minh"));

        assertThat(planStatus(planId)).isEqualTo("ACTIVE");
        assertThat(sessionsOf(planId)).containsExactly("2030-03-06 PLANNED", "2030-03-08 PLANNED");
        assertThat(published.stream(PlanReviewed.class)).contains(
                new PlanReviewed(next, ha.memberId(), minhId, false, "Chỉ số đã cũ: em đo lại giúp anh"));
        fetch(ha, "/api/me/workout-plans/" + next)
                .andExpect(jsonPath("$.summary.rejectReason").value("Chỉ số đã cũ: em đo lại giúp anh"));
        assertThat(log).doesNotContain("em đo lại giúp anh");

        reject(minh, next, "Lần nữa").andExpect(jsonPath("$.code").value("PLAN_NOT_PENDING_REVIEW"));
        submitted(ha);
    }

    @Test
    void traLaiPhaiCoLyDo() throws Exception {
        for (String reason : List.of("", "  a ", "x".repeat(256), "có\nxuống dòng")) {
            reject(minh, planId, reason).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("reason"));
        }
        assertThat(planStatus(planId)).isEqualTo("PENDING_REVIEW");
    }

    // ------------------------------------------------------------- Phần chung

    private interface Change {

        void apply(Map<String, Object> edit);
    }

    private Map<String, Object> edited(Change change) throws Exception {
        Map<String, Object> edit = editOf(minh, planId);
        change.apply(edit);
        return edit;
    }

    private void invalid(String field, Change change) throws Exception {
        Map<String, Object> before = editOf(minh, planId);
        put(minh, planId, edited(change)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
        assertThat(editOf(minh, planId)).isEqualTo(before);
    }

    private ResultActions refused(Map<String, Object> edit, String code) throws Exception {
        Map<String, Object> before = editOf(minh, planId);
        ResultActions result = put(minh, planId, edit).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.meta.issues", not(hasSize(0))));
        assertThat(editOf(minh, planId)).isEqualTo(before);
        return result;
    }

    private void refusedApproval(String code) throws Exception {
        approve(minh, planId).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.meta.issues", not(hasSize(0))));
        assertThat(planStatus(planId)).isEqualTo("PENDING_REVIEW");
    }

    private void assertNotFoundFor(String bearer) throws Exception {
        trainerGet(bearer, "/workout-plans/" + planId).andExpect(status().isNotFound());
        put(bearer, planId, Map.of("splitId", 1, "sessions", List.of(
                Map.of("templateId", 1, "dayOfWeek", 1, "exercises", List.of(exercise(1)))))).andExpect(status().isNotFound());
        approve(bearer, planId).andExpect(status().isNotFound());
        reject(bearer, planId, "Không hợp").andExpect(status().isNotFound());
    }

    /** Kế hoạch sinh sau khi khai đau vai nên chưa có bài nào chống chỉ định với vai. */
    private void submitWithShoulderInjury() throws Exception {
        reject(minh, planId, "Tạo lại").andExpect(status().isOk());
        save(ha, profile("injuredRegions", List.of("SHOULDER"))).andExpect(status().isOk());
        planId = submitted(ha);
    }

    private void keepShoulderExercise() throws Exception {
        submitWithShoulderInjury();
        put(minh, planId, withShoulderExercise("Có kèm")).andExpect(status().isOk());
    }

    /** Vùng không bài nào trong kế hoạch chống chỉ định. */
    private String unusedRegion() {
        return jdbc.queryForList("""
                SELECT r FROM unnest(ARRAY['NECK','ELBOW','WRIST','LOWER_BACK','HIP','KNEE','ANKLE']) r
                WHERE r NOT IN (SELECT c.body_region FROM exercise_contraindication c
                                JOIN workout_plan_exercise e ON e.exercise_id = c.exercise_id
                                JOIN workout_plan_session s ON s.id = e.plan_session_id WHERE s.plan_id = ?)""",
                String.class, planId).getFirst();
    }

    /** Thay bài đầu của buổi 1 bằng bài chống chỉ định với vai. */
    private Map<String, Object> withShoulderExercise(String reason) throws Exception {
        Map<String, Object> edit = editOf(minh, planId);
        Map<String, Object> item = exercise(shoulderExercise());
        item.put("overrideReason", reason);
        exercisesIn(edit, 0).set(0, item);
        return edit;
    }

    private long shoulderExercise() {
        return jdbc.queryForObject("""
                SELECT e.id FROM exercise e JOIN exercise_contraindication c ON c.exercise_id = e.id AND c.body_region = 'SHOULDER'
                WHERE e.measurement_type = 'REPS' AND e.impact_level = 'LOW' AND e.status = 'PUBLISHED' ORDER BY e.id DESC LIMIT 1""", Long.class);
    }

    private Map<String, Object> exercise(long id) {
        return new HashMap<>(Map.of("exerciseId", id, "sets", 3, "repMin", 8, "repMax", 10, "restSeconds", 60));
    }

    private ResultActions trainerGet(String bearer, String path) throws Exception {
        return mockMvc.perform(get("/api/trainer" + path).header("Authorization", bearer));
    }

    private ResultActions check(String bearer, long memberId, Map<String, Object> edit) throws Exception {
        Map<String, Object> request = new HashMap<>(edit);
        request.put("memberId", memberId);
        return mockMvc.perform(post("/api/trainer/workout-plans/check").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(TestAccounts.json(request)));
    }

    private long membershipOf(Person person) {
        return jdbc.queryForObject(
                "SELECT id FROM membership WHERE member_id = ? AND status = 'ACTIVE'", Long.class, person.memberId());
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}

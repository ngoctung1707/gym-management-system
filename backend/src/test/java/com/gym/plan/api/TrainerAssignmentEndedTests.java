package com.gym.plan.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.appointment.AppointmentApi;
import com.gym.membership.MembershipApi;
import com.gym.plan.PlanApi;
import com.gym.plan.PlanTestSupport;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** UC-PLAN-07, E1: PT thôi phụ trách khi kế hoạch còn chờ duyệt. */
@Timeout(60)
class TrainerAssignmentEndedTests extends PlanTestSupport {

    @Autowired
    private AppointmentApi appointments;

    @Autowired
    private MembershipApi membershipApi;

    @Autowired
    private PlanApi plans;

    private Person ha;
    private String minh;
    private long membershipId;
    private long planId;

    @BeforeEach
    void submitPlan() throws Exception {
        ha = readyMember("ha");
        membershipId = withSessions(jdbc.queryForObject(
                "SELECT id FROM membership WHERE member_id = ?", Long.class, ha.memberId()), 8);
        withTrainer(ha);
        minh = accounts.bearer(mockMvc, "minh@gym.test");
        planId = submitted(ha);
    }

    @Test
    void doiPtThiHoiVienGuiLaiChoNguoiMoi() throws Exception {
        long lanId = trainer("lan", 20);

        assign(admin(), lanId).andExpect(status().isCreated());

        assertThat(planStatus(planId)).isEqualTo("DRAFT");
        approve(minh, planId).andExpect(status().isNotFound());
        String lan = accounts.bearer(mockMvc, "lan@gym.test");
        approve(lan, planId).andExpect(status().isNotFound());

        apply(ha, planId).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING_REVIEW"));
        approve(lan, planId).andExpect(status().isOk()).andExpect(jsonPath("$.reviewerName").value("lan"));
    }

    @Test
    void chonLaiDungPtThiKhongDoiGi() throws Exception {
        long minhId = jdbc.queryForObject("SELECT trainer_id FROM trainer_assignment", Long.class);

        assign(admin(), minhId).andExpect(status().isCreated());

        assertThat(planStatus(planId)).isEqualTo("PENDING_REVIEW");
    }

    @Test
    void goiHetHanThiKeHoachVeNhap() {
        membershipApi.rollOver(ha.memberId(), TODAY.plusDays(90));

        assertThat(statusOf(membershipId)).isEqualTo("EXPIRED");
        assertThat(planStatus(planId)).isEqualTo("DRAFT");
    }

    @Test
    void phanCongQuaNgayThiKeHoachVeNhap() {
        jdbc.update("UPDATE trainer_assignment SET start_date = ?, end_date = ?", TODAY.minusDays(9), TODAY.minusDays(1));

        assertThat(appointments.endOverdueAssignment(ha.memberId(), TODAY)).isTrue();

        assertThat(planStatus(planId)).isEqualTo("DRAFT");
    }

    /** Kế hoạch tạo từ ba ngày trước: hạn 24 giờ phải tính từ lúc quay về nháp. */
    @Test
    void hanCuaNhapTinhLaiTuLucQuayVe() throws Exception {
        clock.set("2030-03-07T09:00:00");
        assign(admin(), trainer("lan", 20)).andExpect(status().isCreated());

        assertThat(plans.membersWithExpiredDraft()).isEmpty();
        assertThat(plans.archiveExpiredDraft(ha.memberId())).isFalse();

        clock.set("2030-03-08T09:00:01");
        assertThat(plans.membersWithExpiredDraft()).containsExactly(ha.memberId());
        assertThat(plans.archiveExpiredDraft(ha.memberId())).isTrue();
        assertThat(planStatus(planId)).isEqualTo("ARCHIVED");
    }

    @Test
    void daCoNhapKhacThiGiuBanTaoSau() throws Exception {
        long newer = draft(ha);

        assign(admin(), trainer("lan", 20)).andExpect(status().isCreated());

        assertThat(planStatus(newer)).isEqualTo("DRAFT");
        assertThat(planStatus(planId)).isEqualTo("ARCHIVED");
    }

    /** Không còn PT chịu trách nhiệm thì lý do đã ghi không cứu được bài chống chỉ định. */
    @Test
    void nhapCoBaiPtGiuKhongApDungDuoc() throws Exception {
        reject(minh, planId, "Tạo lại").andExpect(status().isOk());
        save(ha, profile("injuredRegions", List.of("SHOULDER"))).andExpect(status().isOk());
        planId = submitted(ha);
        long shoulder = jdbc.queryForObject("""
                SELECT e.id FROM exercise e JOIN exercise_contraindication c ON c.exercise_id = e.id AND c.body_region = 'SHOULDER'
                WHERE e.measurement_type = 'REPS' AND e.impact_level = 'LOW' ORDER BY e.id DESC LIMIT 1""", Long.class);
        Map<String, Object> edit = editOf(minh, planId);
        exercisesIn(edit, 0).set(0, Map.of("exerciseId", shoulder, "sets", 3, "repMin", 8, "repMax", 10,
                "restSeconds", 60, "overrideReason", "Có kèm"));
        put(minh, planId, edit).andExpect(status().isOk());
        membershipApi.rollOver(ha.memberId(), TODAY.plusDays(90));
        membership(ha, packageOf(30, 1_000_000, 0), "ACTIVE", TODAY, TODAY.plusDays(29));

        apply(ha, planId).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PLAN_OUTDATED"));
    }

    /** Chỉ một bên thắng: duyệt được trước khi đổi, hoặc đổi xong thì PT cũ không duyệt được nữa. */
    @Test
    void duyetCungLucVoiDoiPt() throws Exception {
        String admin = admin();
        long lanId = trainer("lan", 20);

        List<Integer> results = together(
                () -> approve(minh, planId).andReturn().getResponse().getStatus(),
                () -> assign(admin, lanId).andReturn().getResponse().getStatus());

        assertThat(results.get(1)).isEqualTo(201);
        assertThat(results.get(0)).isIn(200, 404);
        assertThat(planStatus(planId)).isEqualTo(results.get(0) == 200 ? "ACTIVE" : "DRAFT");
    }

    private ResultActions assign(String admin, long trainerId) throws Exception {
        return mockMvc.perform(post("/api/admin/assignments").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(TestAccounts.json(Map.of("memberId", ha.memberId(), "trainerId", trainerId))));
    }
}

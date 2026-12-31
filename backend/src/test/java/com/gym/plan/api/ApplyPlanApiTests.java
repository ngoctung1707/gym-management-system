package com.gym.plan.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.plan.PlanPendingReview;
import com.gym.plan.PlanTestSupport;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/** UC-PLAN-03, phần áp dụng. */
@Timeout(60)
@RecordApplicationEvents
class ApplyPlanApiTests extends PlanTestSupport {

    @Autowired
    private ApplicationEvents published;

    @Test
    void khongCoPtThiChayTuNgayMai() throws Exception {
        Person ha = readyMember("ha");
        long planId = draft(ha);

        apply(ha, planId).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.startDate").value("2030-03-05"))
                .andExpect(jsonPath("$.endDate").value("2030-04-29"))
                .andExpect(jsonPath("$.totalWeeks").value(8))
                .andExpect(jsonPath("$.nextSessionDate").value("2030-03-06"));

        assertThat(sessionsOf(planId)).containsExactly("2030-03-06 PLANNED", "2030-03-08 PLANNED");
        assertThat(jdbc.queryForMap("SELECT type, granted_by FROM consent_record WHERE member_id = ?", ha.memberId()))
                .containsEntry("type", "PLAN_DISCLAIMER").containsEntry("granted_by", "MEMBER");
        // Mỗi buổi thật có đủ bài của buổi mẫu
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM workout_session s JOIN workout_plan_exercise p ON p.plan_session_id = s.plan_session_id
                LEFT JOIN workout_session_exercise e ON e.session_id = s.id AND e.plan_exercise_id = p.id
                WHERE e.id IS NULL OR e.exercise_id <> p.exercise_id""", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM workout_session_exercise", Integer.class)).isPositive();
        assertThat(published.stream(PlanPendingReview.class)).isEmpty();
    }

    @Test
    void coPtThiChoDuyet() throws Exception {
        Person ha = readyMember("ha");
        long trainerId = withTrainer(ha);
        long planId = draft(ha);

        apply(ha, planId).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.startDate").isEmpty())
                .andExpect(jsonPath("$.nextSessionDate").isEmpty());

        assertThat(sessionsOf(planId)).isEmpty();
        assertThat(published.stream(PlanPendingReview.class))
                .containsExactly(new PlanPendingReview(planId, ha.memberId(), trainerId));

        long another = draft(ha);
        apply(ha, another).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("REVIEW_IN_PROGRESS"));
        apply(ha, planId).andExpect(jsonPath("$.code").value("PLAN_NOT_DRAFT"));
    }

    @Test
    void bamHaiLanChiApDungMotLan() throws Exception {
        Person ha = readyMember("ha");
        long planId = draft(ha);

        assertThat(together(
                () -> apply(ha, planId).andReturn().getResponse().getContentAsString(),
                () -> apply(ha, planId).andReturn().getResponse().getContentAsString()))
                .filteredOn(body -> body.contains("PLAN_NOT_DRAFT")).hasSize(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM consent_record", Integer.class)).isOne();
        assertThat(sessionsOf(planId)).hasSize(2);
    }

    /** Hai bản nháp không thể có sẵn cùng lúc, nên kế hoạch thay thế luôn được tạo sau. */
    @Test
    void keHoachMoiThayKeHoachCu() throws Exception {
        clock.set("2030-03-10T09:00:00");
        Person ha = readyMember("ha");
        long old = draft(ha);
        apply(ha, old).andExpect(status().isOk());

        clock.set("2030-03-11T09:00:00");
        save(ha, profile("availableDays", List.of(2, 4, 6))).andExpect(status().isOk());
        long next = draft(ha);
        apply(ha, next).andExpect(status().isOk()).andExpect(jsonPath("$.nextSessionDate").value("2030-03-14"));

        assertThat(planStatus(old)).isEqualTo("ARCHIVED");
        assertThat(sessionsOf(old))
                .containsExactly("2030-03-11 PLANNED", "2030-03-13 SKIPPED", "2030-03-15 SKIPPED");
        assertThat(jdbc.queryForList("""
                SELECT DISTINCT status_reason FROM workout_session WHERE status = 'SKIPPED'""", String.class))
                .containsExactly("PLAN_REPLACED");
        // Thứ Hai còn buổi Toàn thân của kế hoạch cũ, nên bỏ buổi thứ Ba
        assertThat(sessionsOf(next)).containsExactly("2030-03-14 PLANNED", "2030-03-16 PLANNED");

        fetch(ha, "/api/me/workout-plans").andExpect(jsonPath("$[*].id", containsInAnyOrder((int) old, (int) next)));
        fetch(ha, "/api/me/workout-plans?status=ACTIVE").andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(next));
        fetch(ha, "/api/me/workout-plans?status=LA").andExpect(status().isBadRequest());
    }

    /** Buổi thay thế mang ngày gốc của buổi bị lỡ, không phải ngày đã lùi. */
    @Test
    void tuanCoNgayNghiLe() throws Exception {
        jdbc.update("INSERT INTO gym_closure(closed_on, reason) VALUES ('2030-03-06', 'Nghỉ lễ')");
        Person ha = readyMember("ha");
        long planId = draft(ha);

        apply(ha, planId).andExpect(status().isOk()).andExpect(jsonPath("$.nextSessionDate").value("2030-03-08"));

        assertThat(sessionsOf(planId)).containsExactly(
                "2030-03-06 RESCHEDULED", "2030-03-08 PLANNED gốc 2030-03-06", "2030-03-08 SKIPPED");
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM workout_session n JOIN workout_session o ON o.id = n.rescheduled_from_id
                WHERE o.status = 'RESCHEDULED' AND o.plan_session_id = n.plan_session_id""", Integer.class)).isOne();
    }

    @Test
    void phaiDanhDauDaDocLuuY() throws Exception {
        Person ha = readyMember("ha");
        long planId = draft(ha);

        apply(ha, planId, "{\"disclaimerAccepted\": false}").andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.code").value("DISCLAIMER_REQUIRED"));
        apply(ha, planId, "{}").andExpect(status().isBadRequest());
        assertThat(planStatus(planId)).isEqualTo("DRAFT");
    }

    @Test
    void hetGoiThiKhongApDungDuoc() throws Exception {
        Person ha = readyMember("ha");
        long planId = draft(ha);
        jdbc.update("UPDATE membership SET status = 'EXPIRED'");

        apply(ha, planId).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MEMBERSHIP_REQUIRED"));
    }

    /** Đau gối sau khi tạo nháp: nháp có thể chứa bài chống chỉ định nên không áp dụng nữa. */
    @Test
    void hoSoDoiSauKhiTaoNhap() throws Exception {
        Person ha = readyMember("ha");
        long planId = draft(ha);

        for (Map.Entry<String, Object> change : Map.<String, Object>of(
                "injuredRegions", List.of("KNEE", "SHOULDER", "LOWER_BACK"),
                "availableDays", List.of(2, 4, 6),
                "maxSessionMinutes", 30,
                "level", "INTERMEDIATE",
                "goalId", goal("RECOMPOSITION")).entrySet()) {
            save(ha, profile(change.getKey(), change.getValue())).andExpect(status().isOk());
            outdated(ha, planId);
        }
        save(ha, profile()).andExpect(status().isOk());
        apply(ha, planId).andExpect(status().isOk());
    }

    @Test
    void mucVaDapBiSietThiNhapCu() throws Exception {
        Person ha = readyMember("ha");
        long planId = draft(ha);
        long exerciseId = jdbc.queryForObject(FIRST_EXERCISE, Long.class, planId);
        String before = jdbc.queryForObject("SELECT impact_level FROM exercise WHERE id = ?", String.class, exerciseId);
        jdbc.update("UPDATE exercise SET impact_level = 'HIGH' WHERE id = ?", exerciseId);
        try {
            clock.set(TODAY + "T10:00:00");
            measure(ha, "95");
            outdated(ha, planId);

            // Nới lại thì nháp dùng được
            clock.set(TODAY + "T11:00:00");
            measure(ha, "60");
            apply(ha, planId).andExpect(status().isOk());
        } finally {
            jdbc.update("UPDATE exercise SET impact_level = ? WHERE id = ?", before, exerciseId);
        }
    }

    @Test
    void baiBiAnThiNhapCu() throws Exception {
        Person ha = readyMember("ha");
        long planId = draft(ha);
        jdbc.update("UPDATE exercise SET status = 'ARCHIVED' WHERE id = (" + FIRST_EXERCISE + ")", planId);

        outdated(ha, planId);
        // Bài đã ẩn vẫn xem được trong kế hoạch cũ
        fetch(ha, "/api/me/workout-plans/" + planId).andExpect(status().isOk())
                .andExpect(jsonPath("$.sessions[0].exercises[0].exercise.name").isNotEmpty());
    }

    @Test
    void nhapQuaHaiMuoiTuGio() throws Exception {
        Person ha = readyMember("ha");
        long planId = draft(ha);

        clock.set("2030-03-05T09:00:01");
        outdated(ha, planId);
        clock.set("2030-03-05T09:00:00");
        apply(ha, planId).andExpect(status().isOk());
    }

    private static final String FIRST_EXERCISE = """
            SELECT e.exercise_id FROM workout_plan_exercise e JOIN workout_plan_session s ON s.id = e.plan_session_id
            WHERE s.plan_id = ? ORDER BY s.session_order, e.order_in_session LIMIT 1""";

    private void outdated(Person person, long planId) throws Exception {
        apply(person, planId).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PLAN_OUTDATED"));
        assertThat(planStatus(planId)).isEqualTo("DRAFT");
    }
}

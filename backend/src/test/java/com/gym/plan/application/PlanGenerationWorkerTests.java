package com.gym.plan.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.job.application.JobRunner;
import com.gym.plan.PlanTestSupport;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.plan.domain.WorkoutPlanRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

/** Phần không gọi được qua API: khởi động lại, lỗi giữa chừng, tác vụ dọn nháp, sinh lịch chạy lại. */
@Timeout(60)
class PlanGenerationWorkerTests extends PlanTestSupport {

    @Autowired
    private PlanGenerationWorker worker;

    @Autowired
    private WorkoutSessionService sessions;

    @Autowired
    private WorkoutPlanRepository plans;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private JobRunner jobs;

    @ParameterizedTest
    @ValueSource(strings = {"QUEUED", "RUNNING"})
    void khoiDongLaiThiDongYeuCauConDo(String before) throws Exception {
        Person ha = readyMember("ha");
        long id = request(ha, before, "FULL_BODY");
        generate(ha, "{}").andExpect(jsonPath("$.code").value("GENERATION_IN_PROGRESS"));

        worker.afterSingletonsInstantiated();

        fetch(ha, "/api/me/plan-generations/" + id).andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"));
        draft(ha);
    }

    @Test
    void hoSoDoiLamMatKieuLich() throws Exception {
        Person ha = readyMember("ha");
        long id = request(ha, "QUEUED", "PPL");

        worker.run(id);

        assertThat(await(ha, id)).containsEntry("status", "FAILED").containsEntry("errorCode", "INTERNAL_ERROR");
        assertThat(ai.requests).isEmpty();
    }

    /** Yêu cầu bị đóng ở nơi khác trong lúc AI đang nghĩ: bản nháp vừa lưu phải mất theo transaction. */
    @Test
    void loiLucLuuThiKhongConKeHoachDo() throws Exception {
        Person ha = readyMember("ha");
        long id = request(ha, "QUEUED", "FULL_BODY");
        ai.answer(request -> {
            jdbc.update("UPDATE plan_generation SET status = 'FAILED', error_code = 'INTERNAL_ERROR' WHERE id = ?", id);
            return FakeAi.valid(request);
        });

        worker.run(id);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM workout_plan", Integer.class)).isZero();
        assertThat(await(ha, id)).containsEntry("status", "FAILED");
    }

    private long request(Person person, String status, String split) {
        return jdbc.queryForObject("""
                INSERT INTO plan_generation(member_id, type, status, split_id, created_at)
                VALUES (?, 'WORKOUT', ?, ?, ?::timestamptz) RETURNING id""",
                Long.class, person.memberId(), status, split(split), TODAY + "T09:00:00+07:00");
    }

    @Test
    void tacVuDemLuuTruNhapQuaHan() throws Exception {
        Person ha = readyMember("ha");
        Person an = readyMember("an");
        long old = draft(ha);
        clock.set("2030-03-04T20:00:00");
        long fresh = draft(an);
        clock.set("2030-03-05T10:00:00");

        assertThat(jobs.runOnDemand("membershipRollover", LocalDate.parse("2030-03-05")).processedCount()).isOne();

        assertThat(planStatus(old)).isEqualTo("ARCHIVED");
        assertThat(planStatus(fresh)).isEqualTo("DRAFT");
        assertThat(jobs.runOnDemand("membershipRollover", LocalDate.parse("2030-03-05")).processedCount()).isZero();
    }

    /** Buổi thứ Ba bị bỏ vì trùng nhóm cơ với buổi thứ Hai của kế hoạch cũ; chạy lại không được tạo nó. */
    @Test
    void sinhLichChayLaiKhongTaoThem() throws Exception {
        clock.set("2030-03-10T09:00:00");
        Person ha = readyMember("ha");
        apply(ha, draft(ha)).andExpect(status().isOk());
        clock.set("2030-03-11T09:00:00");
        save(ha, profile("availableDays", List.of(2, 4, 6))).andExpect(status().isOk());
        long planId = draft(ha);
        apply(ha, planId).andExpect(status().isOk());
        List<String> expected = List.of("2030-03-14 PLANNED", "2030-03-16 PLANNED");

        for (String day : List.of("2030-03-11", "2030-03-12", "2030-03-15")) {
            clock.set(day + "T09:00:00");
            generateWeek(ha, planId, "2030-03-11");
            assertThat(sessionsOf(planId)).isEqualTo(expected);
        }

        generateWeek(ha, planId, "2030-03-18");
        assertThat(sessionsOf(planId)).containsExactly("2030-03-14 PLANNED", "2030-03-16 PLANNED",
                "2030-03-19 PLANNED", "2030-03-21 PLANNED", "2030-03-23 PLANNED");
    }

    private void generateWeek(Person person, long planId, String monday) {
        transaction.executeWithoutResult(status -> {
            WorkoutPlan plan = plans.findByIdAndMemberId(planId, person.memberId()).orElseThrow();
            sessions.generateWeek(plan, LocalDate.parse(monday));
        });
    }

    @Test
    void khongDuBaiThiBaoRoLyDo() throws Exception {
        Person ha = readyMember("ha");
        jdbc.update("UPDATE exercise SET status = 'ARCHIVED' WHERE status = 'PUBLISHED'");
        long id = request(ha, "QUEUED", "FULL_BODY");

        worker.run(id);

        assertThat(await(ha, id)).containsEntry("status", "FAILED").containsEntry("errorCode", "NOT_ENOUGH_EXERCISES");
    }
}

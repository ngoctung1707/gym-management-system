package com.gym.plan.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.plan.PlanTestSupport;
import com.gym.plan.domain.AiUnavailableException;
import com.gym.plan.domain.PlanViolation.Code;
import com.gym.plan.domain.SelectedExercise;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** UC-PLAN-03, phần chọn kiểu lịch và tạo bản nháp. */
@Timeout(60)
class PlanGenerationApiTests extends PlanTestSupport {

    @Test
    void taoBanNhapBangAi() throws Exception {
        Person ha = readyMember("ha");

        long planId = draft(ha);

        fetch(ha, "/api/me/workout-plans/" + planId).andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.status").value("DRAFT"))
                .andExpect(jsonPath("$.summary.generatedBy").value("AI"))
                .andExpect(jsonPath("$.sessions.length()").value(3))
                .andExpect(jsonPath("$.sessions[*].dayOfWeek", contains(1, 3, 5)))
                .andExpect(jsonPath("$.sessions[0].exercises[0].exercise.name").isNotEmpty())
                .andExpect(jsonPath("$.summary.totalWeeks").value(8))
                .andExpect(jsonPath("$.disclaimer").value(startsWith("Kế hoạch này do AI gợi ý")));
        assertThat(jdbc.queryForMap("SELECT provider, model, attempts, error_code, error_detail FROM plan_generation"))
                .containsEntry("provider", "GIA").containsEntry("attempts", 1)
                .containsEntry("error_code", null).containsEntry("error_detail", null);
    }

    /** Mỗi người chỉ có một bản nháp. */
    @Test
    void taoLaiThiBanNhapCuDuocLuuTru() throws Exception {
        Person ha = readyMember("ha");
        long first = draft(ha);
        long second = draft(ha);

        assertThat(planStatus(first)).isEqualTo("ARCHIVED");
        assertThat(planStatus(second)).isEqualTo("DRAFT");
        assertThat(jdbc.queryForList("SELECT member_id FROM workout_session", Long.class)).isEmpty();
    }

    /** Lần đầu vừa sai số lần lặp vừa quá thời lượng, đúng như Gemini thật đã trả ở lần đo 31/12/2026. */
    @Test
    void aiSaiThiGoiLaiKemLoi() throws Exception {
        Person ha = measuredMember("ha");
        save(ha, profile("maxSessionMinutes", 45)).andExpect(status().isOk());
        ai.answer(request -> {
            List<List<SelectedExercise>> sessions = FakeAi.valid(request);
            return ai.requests.size() > 1 ? sessions : broken(sessions);
        });

        assertThat(generatedBy(draft(ha))).isEqualTo("AI");

        assertThat(ai.previousErrors).hasSize(2);
        assertThat(ai.previousErrors.get(0)).isEmpty();
        assertThat(ai.previousErrors.get(1)).extracting(violation -> violation.code())
                .contains(Code.INVALID_TARGET, Code.DURATION_EXCEEDED);
        assertThat(jdbc.queryForObject("SELECT attempts FROM plan_generation", Integer.class)).isEqualTo(2);
    }

    @Test
    void aiSaiBaLanThiDungBoQuyTac() throws Exception {
        Person ha = readyMember("ha");
        ai.answer(request -> broken(FakeAi.valid(request)));

        assertThat(generatedBy(draft(ha))).isEqualTo("RULE");

        assertThat(ai.requests).hasSize(3);
        assertThat(jdbc.queryForObject("SELECT error_detail FROM plan_generation", String.class))
                .isEqualTo("AI_REJECTED:DURATION_EXCEEDED,INVALID_TARGET");
    }

    @Test
    void khongGoiDuocAiVanRaKeHoach() throws Exception {
        Person ha = readyMember("ha");
        ai.answer(request -> {
            throw new AiUnavailableException("Mất mạng");
        });

        assertThat(generatedBy(draft(ha))).isEqualTo("RULE");

        assertThat(ai.requests).hasSize(1);
        assertThat(jdbc.queryForMap("SELECT status, error_code, error_detail FROM plan_generation"))
                .containsEntry("status", "SUCCEEDED").containsEntry("error_code", null)
                .containsEntry("error_detail", "AI_UNAVAILABLE");
    }

    /** Buổi đầu có bài 0 hiệp, buổi hai nghỉ quá lâu nên quá thời lượng. */
    private static List<List<SelectedExercise>> broken(List<List<SelectedExercise>> sessions) {
        List<List<SelectedExercise>> broken = new ArrayList<>(sessions);
        broken.set(0, sessions.get(0).stream().map(exercise -> with(exercise, 0, exercise.restSeconds())).toList());
        broken.set(1, sessions.get(1).stream().map(exercise -> with(exercise, 10, 600)).toList());
        return broken;
    }

    private static SelectedExercise with(SelectedExercise exercise, int sets, int restSeconds) {
        return new SelectedExercise(exercise.exerciseId(), sets, exercise.repMin(), exercise.repMax(),
                exercise.durationSeconds(), restSeconds);
    }

    /** Yêu cầu đã lưu xong và không kết nối nào còn mở transaction trong lúc AI đang nghĩ. */
    @Test
    void khongGiuTransactionTrongLucGoiAi() throws Exception {
        Person ha = readyMember("ha");
        List<Object> seen = new ArrayList<>();
        ai.answer(request -> {
            seen.add(jdbc.queryForObject("SELECT status FROM plan_generation", String.class));
            seen.add(jdbc.queryForObject("""
                    SELECT count(*) FROM pg_stat_activity
                    WHERE datname = current_database() AND state LIKE 'idle in transaction%'""", Integer.class));
            return FakeAi.valid(request);
        });

        draft(ha);

        assertThat(seen).containsExactly("RUNNING", 0);
    }

    /** Luồng nền chờ luồng gọi AI: chung một nhóm có hạn thì chừng này yêu cầu sẽ chờ nhau mãi. */
    @Test
    void nhieuYeuCauCungLucDeuXong() throws Exception {
        int threads = 4;
        List<Person> people = new ArrayList<>();
        for (int i = 0; i < threads + 2; i++) {
            people.add(readyMember("nguoi" + i));
        }
        CyclicBarrier allThreadsBusy = new CyclicBarrier(threads);
        ai.answer(request -> {
            if (ai.requests.size() <= threads) {
                try {
                    allThreadsBusy.await(10, TimeUnit.SECONDS);
                } catch (java.util.concurrent.BrokenBarrierException | java.util.concurrent.TimeoutException e) {
                    throw new IllegalStateException(e);
                }
            }
            return FakeAi.valid(request);
        });

        List<Long> ids = new ArrayList<>();
        for (Person person : people) {
            ids.add(idOf(generate(person, "{}").andExpect(status().isAccepted())));
        }

        for (int i = 0; i < people.size(); i++) {
            assertThat(await(people.get(i), ids.get(i))).containsEntry("status", "SUCCEEDED");
        }
        assertThat(jdbc.queryForList("SELECT DISTINCT generated_by FROM workout_plan", String.class))
                .containsExactly("AI");
    }

    @Test
    void bamHaiLanChiMotYeuCauChay() throws Exception {
        Person ha = readyMember("ha");
        CountDownLatch finish = new CountDownLatch(1);
        ai.answer(request -> {
            finish.await(20, TimeUnit.SECONDS);
            return FakeAi.valid(request);
        });

        List<String> bodies = together(
                () -> generate(ha, "{}").andReturn().getResponse().getContentAsString(),
                () -> generate(ha, "{}").andReturn().getResponse().getContentAsString());

        long id = jdbc.queryForObject("SELECT id FROM plan_generation", Long.class);
        assertThat(bodies).filteredOn(body -> body.contains("GENERATION_IN_PROGRESS")).singleElement()
                .satisfies(body -> assertThat(JsonPath.<Number>read(body, "$.meta.generationId").longValue()).isEqualTo(id));
        finish.countDown();
        assertThat(await(ha, id)).containsEntry("status", "SUCCEEDED");
        generate(ha, "{}").andExpect(status().isAccepted());
    }

    @Test
    void thieuDieuKienThiBaoDungMa() throws Exception {
        expect(member("chuagoi"), "MEMBERSHIP_REQUIRED");

        Person noMetric = member("chuado");
        membership(noMetric, packageOf(90, 1_000_000, 0), "ACTIVE", TODAY, TODAY.plusDays(89));
        expect(noMetric, "BODY_METRIC_REQUIRED");

        Person noProfile = measuredMember("chuakhai");
        expect(noProfile, "TRAINING_PROFILE_REQUIRED");
        fetch(noProfile, "/api/me/workout-plans/split-options").andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("TRAINING_PROFILE_REQUIRED"));

        Person competitor = readyMember("thidau");
        withTrainer(competitor);
        save(competitor, profile("goalId", goal("COMPETITION"))).andExpect(status().isOk());
        expect(competitor, "GOAL_REQUIRES_TRAINER");

        assertThat(jdbc.queryForObject("SELECT count(*) FROM plan_generation", Integer.class)).isZero();
        assertThat(ai.requests).isEmpty();
    }

    private void expect(Person person, String code) throws Exception {
        generate(person, "{}").andExpect(status().is4xxClientError()).andExpect(jsonPath("$.code").value(code));
    }

    /** BR-50. Phiên đăng nhập còn hạn mà ngày sinh vừa được sửa thì vẫn không được dùng AI. */
    @Test
    void duoi18TuoiKhongDuocDungAi() throws Exception {
        Person ha = readyMember("ha");
        jdbc.update("UPDATE member SET date_of_birth = '2012-03-05' WHERE id = ?", ha.memberId());

        generate(ha, "{}").andExpect(status().isForbidden());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM plan_generation", Integer.class)).isZero();
        assertThat(ai.requests).isEmpty();
    }

    @Test
    void chiNhanKieuLichDuDieuKien() throws Exception {
        Person ha = readyMember("ha");
        fetch(ha, "/api/me/workout-plans/split-options").andExpect(status().isOk())
                .andExpect(jsonPath("$.options[0].splitId").value(split("FULL_BODY")))
                .andExpect(jsonPath("$.options[0].recommended").value(true));

        generate(ha, "{\"splitId\": " + split("PPL") + "}").andExpect(jsonPath("$.code").value("SPLIT_NOT_ELIGIBLE"));
        generate(ha, "{\"splitId\": 999999}").andExpect(jsonPath("$.code").value("SPLIT_NOT_ELIGIBLE"));
        long id = idOf(generate(ha, "{\"splitId\": " + split("FULL_BODY") + "}").andExpect(status().isAccepted()));
        assertThat(await(ha, id)).containsEntry("status", "SUCCEEDED");
    }

    /** BR-56: đau vai thì buổi riêng cho vai không đủ bài, nên không còn kiểu mỗi buổi một nhóm cơ. */
    @Test
    void dauVaiKhongConKieuMoiBuoiMotNhomCo() throws Exception {
        Person ha = measuredMember("ha");
        Map<String, Object> profile = profile("availableDays", List.of(1, 2, 3, 4, 5));
        profile.put("goalId", goal("MUSCLE_GAIN"));
        profile.put("level", "INTERMEDIATE");
        save(ha, profile).andExpect(status().isOk());
        fetch(ha, "/api/me/workout-plans/split-options")
                .andExpect(jsonPath("$.options[*].splitId", hasItem((int) split("BRO_SPLIT"))));

        profile.put("injuredRegions", List.of("SHOULDER"));
        save(ha, profile).andExpect(status().isOk());
        fetch(ha, "/api/me/workout-plans/split-options")
                .andExpect(jsonPath("$.options[*].splitId", not(hasItem((int) split("BRO_SPLIT")))))
                .andExpect(jsonPath("$.options[0].recommended").value(true));
    }

    /** Lần hỏng do hệ thống không tính; sang ngày mới thì đếm lại. */
    @Test
    void toiDaNamLanMoiNgay() throws Exception {
        Person ha = readyMember("ha");
        for (int i = 0; i < 5; i++) {
            draft(ha);
        }
        generate(ha, "{}").andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"));

        jdbc.update("""
                UPDATE plan_generation SET status = 'FAILED', error_code = 'INTERNAL_ERROR', workout_plan_id = NULL
                WHERE id = (SELECT min(id) FROM plan_generation)""");
        draft(ha);
        generate(ha, "{}").andExpect(jsonPath("$.code").value("RATE_LIMITED"));

        clock.set("2030-03-05T00:00:00");
        draft(ha);
    }

    @Test
    void yeuCauVaKeHoachCuaNguoiKhacLa404() throws Exception {
        Person ha = readyMember("ha");
        long planId = draft(ha);
        long generationId = jdbc.queryForObject("SELECT id FROM plan_generation", Long.class);
        Person an = readyMember("an");

        fetch(an, "/api/me/plan-generations/" + generationId).andExpect(status().isNotFound());
        fetch(an, "/api/me/workout-plans/" + planId).andExpect(status().isNotFound());
        apply(an, planId).andExpect(status().isNotFound());
        assertThat(planStatus(planId)).isEqualTo("DRAFT");
        fetch(an, "/api/me/workout-plans").andExpect(jsonPath("$.length()").value(0));
    }

    private String generatedBy(long planId) {
        return jdbc.queryForObject("SELECT generated_by FROM workout_plan WHERE id = ?", String.class, planId);
    }
}

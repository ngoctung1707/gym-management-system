package com.gym.plan.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.appointment.TrainingAvailability;
import com.gym.plan.PlanTestSupport;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

/** UC-PLAN-01. */
class TrainingProfileApiTests extends PlanTestSupport {

    @Autowired
    private TrainingAvailability availability;

    @Test
    void thiDauChiChonDuocKhiCoPt() throws Exception {
        Person ha = readyMember("ha");
        fetch(ha, "/api/training-goals").andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(jdbc.queryForObject("SELECT count(*) FROM training_goal", Integer.class))))
                .andExpect(jsonPath("$[?(@.code == 'COMPETITION')].selectable", contains(false)))
                .andExpect(jsonPath("$[?(@.code == 'FAT_LOSS')].selectable", contains(true)));
        save(ha, profile("goalId", goal("COMPETITION"))).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("GOAL_REQUIRES_TRAINER"));

        withTrainer(ha);

        fetch(ha, "/api/training-goals")
                .andExpect(jsonPath("$[?(@.code == 'COMPETITION')].selectable", contains(true)));
        save(ha, profile("goalId", goal("COMPETITION"))).andExpect(status().isOk());
        fetch(ha, "/api/me/workout-plans/split-options").andExpect(status().isOk())
                .andExpect(jsonPath("$.requiresTrainer").value(true))
                .andExpect(jsonPath("$.options", hasSize(0)));

        jdbc.update("UPDATE trainer_assignment SET status = 'ENDED'");
        fetch(ha, "/api/training-goals")
                .andExpect(jsonPath("$[?(@.code == 'COMPETITION')].selectable", contains(false)));
    }

    /** BR-32. Người không phải hội viên không có đánh giá để gợi ý. */
    @Test
    void goiYMucTieuTheoDanhGiaHienTai() throws Exception {
        Person ha = measuredMember("ha");
        fetch(ha, "/api/training-goals").andExpect(jsonPath("$[?(@.suggested == true)]", hasSize(0)));

        clock.set(TODAY + "T10:00:00");
        measure(ha, "95");
        fetch(ha, "/api/training-goals")
                .andExpect(jsonPath("$[?(@.code == 'FAT_LOSS')].suggested", contains(true)))
                .andExpect(jsonPath("$[?(@.code == 'FAT_LOSS')].suggestReason", contains(containsString("BMI"))));

        mockMvc.perform(get("/api/training-goals").header("Authorization", admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.suggested == true)]", hasSize(0)));
    }

    @Test
    void luuRoiDocLaiDungNguyen() throws Exception {
        Person ha = measuredMember("ha");
        fetch(ha, "/api/me/training-profile").andExpect(status().isNotFound());

        Map<String, Object> request = profile("availableDays", List.of(6, 2, 4));
        request.put("injuredRegions", List.of("SHOULDER", "KNEE"));
        request.put("focusMuscleGroupIds", List.of(muscle("GLUTES")));
        request.put("note", "  Tập buổi tối\n ");
        save(ha, request).andExpect(status().isOk());

        fetch(ha, "/api/me/training-profile").andExpect(status().isOk())
                .andExpect(jsonPath("$.goal.code").value("FAT_LOSS"))
                .andExpect(jsonPath("$.level").value("BEGINNER"))
                .andExpect(jsonPath("$.availableDays", contains(2, 4, 6)))
                .andExpect(jsonPath("$.maxSessionMinutes").value(60))
                .andExpect(jsonPath("$.injuredRegions", contains("SHOULDER", "KNEE")))
                .andExpect(jsonPath("$.focusMuscleGroups[0].code").value("GLUTES"))
                .andExpect(jsonPath("$.note").value("Tập buổi tối"))
                .andExpect(jsonPath("$.planImpact").value("NONE"));

        save(ha, profile("note", " ")).andExpect(status().isOk()).andExpect(jsonPath("$.note").isEmpty())
                .andExpect(jsonPath("$.injuredRegions", hasSize(0)))
                .andExpect(jsonPath("$.focusMuscleGroups", hasSize(0)));
        assertThat(availability.find(Set.of(ha.memberId())).get(ha.memberId()))
                .isEqualTo(new TrainingAvailability.Preference(
                        jdbc.queryForObject("SELECT name FROM training_goal WHERE code = 'FAT_LOSS'", String.class),
                        Set.of(1, 3, 5)));
    }

    @Test
    void chuaCoChiSoThiChuaLuuDuoc() throws Exception {
        save(member("ha"), profile()).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("BODY_METRIC_REQUIRED"));
    }

    @Test
    void duLieuSaiBaoDungTruong() throws Exception {
        Person ha = measuredMember("ha");
        invalid(ha, "availableDays", List.of());
        invalid(ha, "availableDays", List.of(1, 1));
        invalid(ha, "availableDays", List.of(1, 1, 2, 3, 4, 5, 6, 7));
        invalid(ha, "maxSessionMinutes", 29);
        invalid(ha, "maxSessionMinutes", 181);
        invalid(ha, "goalId", 999_999);
        invalid(ha, "focusMuscleGroupIds", List.of(999_999));
        invalid(ha, "note", "a".repeat(501));
        invalid(ha, "note", "a\u0000b");
        save(ha, profile("availableDays", List.of(0))).andExpect(status().isBadRequest());
        save(ha, profile("availableDays", List.of(8))).andExpect(status().isBadRequest());
        save(ha, profile("availableDays", Collections.singletonList(null))).andExpect(status().isBadRequest());
        save(ha, profile("level", null)).andExpect(status().isBadRequest());
        save(ha, profile("maxSessionMinutes", 30)).andExpect(status().isOk());
        save(ha, profile("note", "a".repeat(500))).andExpect(status().isOk());
    }

    private void invalid(Person person, String field, Object value) throws Exception {
        save(person, profile(field, value)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    }

    /**
     * BR-25: vẫn ba buổi Đẩy – Kéo – Chân, chỉ dời ngày. Ngày mới của buổi này có thể là ngày cũ của buổi kia, nên chỉ
     * PostgreSQL thật mới cho thấy việc ghi từng buổi có vướng ràng buộc không trùng ngày hay không.
     */
    @ParameterizedTest
    @CsvSource({"135, 356", "246, 467", "356, 135", "467, 246"})
    void chiDoiNgayThiDoiTuTuanSau(String before, String after) throws Exception {
        Person ha = measuredMember("ha");
        save(ha, pushPullLegs(before)).andExpect(status().isOk());
        long planId = draft(ha);
        apply(ha, planId).andExpect(status().isOk());
        assertThat(daysOf(planId)).isEqualTo(days(before));
        List<String> thisWeek = sessionsOf(planId);

        save(ha, pushPullLegs(after)).andExpect(status().isOk())
                .andExpect(jsonPath("$.planImpact").value("DAYS_CHANGED_NEXT_WEEK"));

        assertThat(sessionsOf(planId)).isEqualTo(thisWeek);
        assertThat(daysOf(planId)).isEqualTo(days(after));
        fetch(ha, "/api/me/training-profile").andExpect(jsonPath("$.planImpact").value("NONE"));
    }

    private Map<String, Object> pushPullLegs(String days) {
        Map<String, Object> profile = profile("availableDays", days(days));
        profile.put("goalId", goal("MUSCLE_GAIN"));
        profile.put("level", "INTERMEDIATE");
        return profile;
    }

    private static List<Integer> days(String digits) {
        return digits.chars().mapToObj(digit -> digit - '0').toList();
    }

    @Test
    void anhHuongToiKeHoachDangChay() throws Exception {
        Person ha = readyMember("ha");
        long planId = draft(ha);
        expectImpact(ha, "goalId", goal("RECOMPOSITION"), "NONE");
        save(ha, profile()).andExpect(status().isOk());
        apply(ha, planId).andExpect(status().isOk());

        expectImpact(ha, "goalId", goal("RECOMPOSITION"), "NEW_PLAN_NEEDED");
        expectImpact(ha, "level", "INTERMEDIATE", "NEW_PLAN_NEEDED");
        expectImpact(ha, "maxSessionMinutes", 30, "NEW_PLAN_NEEDED");
        expectImpact(ha, "injuredRegions", List.of("KNEE", "SHOULDER", "LOWER_BACK"), "NEW_PLAN_NEEDED");
        expectImpact(ha, "availableDays", List.of(1), "NEW_PLAN_NEEDED");
        fetch(ha, "/api/me/training-profile").andExpect(jsonPath("$.planImpact").value("NEW_PLAN_NEEDED"));
        expectImpact(ha, "focusMuscleGroupIds", List.of(muscle("GLUTES")), "NONE");
        fetch(ha, "/api/me/training-profile").andExpect(jsonPath("$.planImpact").value("NONE"));
        assertThat(daysOf(planId)).containsExactly(1, 3, 5);
    }

    private void expectImpact(Person person, String field, Object value, String impact) throws Exception {
        save(person, profile(field, value)).andExpect(status().isOk())
                .andExpect(jsonPath("$.planImpact").value(impact));
    }

    /** Áp dụng vào Chủ nhật thì tuần sau đã sinh rồi: đổi ngày phải sinh lại tuần đó. */
    @Test
    void doiNgayThiSinhLaiTuanSau() throws Exception {
        clock.set("2030-03-10T09:00:00");
        Person ha = readyMember("ha");
        long planId = draft(ha);
        apply(ha, planId).andExpect(status().isOk());
        assertThat(sessionsOf(planId))
                .containsExactly("2030-03-11 PLANNED", "2030-03-13 PLANNED", "2030-03-15 PLANNED");

        expectImpact(ha, "availableDays", List.of(2, 4, 6), "DAYS_CHANGED_NEXT_WEEK");
        assertThat(sessionsOf(planId))
                .containsExactly("2030-03-12 PLANNED", "2030-03-14 PLANNED", "2030-03-16 PLANNED");

        // Chờ kế hoạch mới: kế hoạch cũ không được xếp vào ngày đã bỏ
        expectImpact(ha, "availableDays", List.of(2, 6), "NEW_PLAN_NEEDED");
        assertThat(sessionsOf(planId)).containsExactly("2030-03-12 PLANNED", "2030-03-16 PLANNED");
    }

    private long muscle(String code) {
        return jdbc.queryForObject("SELECT id FROM muscle_group WHERE code = ?", Long.class, code);
    }
}

package com.gym.exercise;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.gym.TestAccounts;
import com.gym.membership.MembershipTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Phần chung của kiểm thử bài tập: một Admin, hai huấn luyện viên. Bài do kiểm thử tạo đều do ba người này đăng. */
public abstract class ExerciseTestSupport extends MembershipTestSupport {

    protected String admin;
    protected String minh;
    protected String lan;

    @BeforeEach
    void preparePeople() throws Exception {
        admin = admin();
        trainer("minh", 15);
        trainer("lan", 15);
        minh = accounts.bearer(mockMvc, "minh@gym.test");
        lan = accounts.bearer(mockMvc, "lan@gym.test");
    }

    @AfterEach
    void deleteExercises() {
        jdbc.update("DELETE FROM exercise WHERE created_by_id IN (SELECT id FROM app_user WHERE email LIKE '%@gym.test')");
        jdbc.update("UPDATE equipment SET deleted_at = NULL");
    }

    protected long muscle(String code) {
        return jdbc.queryForObject("SELECT id FROM muscle_group WHERE code = ?", Long.class, code);
    }

    protected long equipment(String name) {
        return jdbc.queryForObject("SELECT id FROM equipment WHERE name = ?", Long.class, name);
    }

    /** Bài hợp lệ, thay hoặc thêm trường bằng {@code changes}. */
    protected Map<String, Object> exercise(Map<String, ?> changes) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("name", "Zeta Press");
        fields.put("nameVi", "Đẩy Zeta");
        fields.put("instructions", "Đứng thẳng.\nĐẩy lên.");
        fields.put("category", "STRENGTH");
        fields.put("mechanic", "COMPOUND");
        fields.put("difficulty", "BEGINNER");
        fields.put("impactLevel", "LOW");
        fields.put("measurementType", "REPS");
        fields.put("perSide", false);
        fields.put("primaryMuscleIds", List.of(muscle("CHEST")));
        fields.put("secondaryMuscleIds", List.of(muscle("TRICEPS")));
        fields.put("contraindications", List.of("SHOULDER"));
        fields.put("equipmentIds", List.of(equipment("Tạ đơn")));
        fields.put("submit", false);
        fields.put("confirmDuplicateName", false);
        fields.putAll(changes);
        return fields;
    }

    protected ResultActions create(String bearer, Map<String, ?> changes) throws Exception {
        return send(post("/api/exercises"), bearer, exercise(changes));
    }

    protected ResultActions update(String bearer, long id, Map<String, ?> changes) throws Exception {
        return send(put("/api/exercises/{id}", id), bearer, exercise(changes));
    }

    protected ResultActions approve(long id, String seen) throws Exception {
        return send(post("/api/exercises/{id}/approve", id), admin, Map.of("submittedAt", seen));
    }

    protected ResultActions reject(long id, String reason) throws Exception {
        return send(post("/api/exercises/{id}/reject", id), admin, Map.of("reason", reason));
    }

    protected ResultActions send(MockHttpServletRequestBuilder request, String bearer, Map<String, ?> body)
            throws Exception {
        return mockMvc.perform(request.header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(TestAccounts.json(body)));
    }

    protected ResultActions fetch(String bearer, String path, Object... variables) throws Exception {
        return mockMvc.perform(get(path, variables).header("Authorization", bearer));
    }

    protected static long exerciseId(ResultActions managed) throws Exception {
        return read(managed, "$.detail.summary.id") instanceof Number id ? id.longValue() : -1;
    }

    protected static String submittedAt(ResultActions managed) throws Exception {
        return (String) read(managed, "$.submittedAt");
    }

    protected static Object read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }

    /** Bài chờ duyệt của Minh. */
    protected ResultActions pending(String name) throws Exception {
        return create(minh, Map.of("name", name, "nameVi", name + " vi", "submit", true));
    }

    protected String statusOfExercise(long id) {
        return jdbc.queryForObject("SELECT status FROM exercise WHERE id = ?", String.class, id);
    }

    protected List<String> audit() {
        return jdbc.queryForList("SELECT action FROM audit_log ORDER BY id", String.class);
    }
}

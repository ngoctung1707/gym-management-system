package com.gym.plan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.body.BodyApi;
import com.gym.body.BodyMeasurement;
import com.gym.membership.MembershipTestSupport;
import com.gym.plan.domain.AiPlanPort;
import com.gym.plan.domain.ExerciseSelectionRequest;
import com.gym.plan.domain.PlanViolation;
import com.gym.plan.domain.RuleBasedExerciseSelector;
import com.gym.plan.domain.SelectedExercise;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Phần chung của kiểm thử kế hoạch tập: AI giả, luồng nền và CSDL thật. Hôm nay là thứ Hai 04/03/2030. */
@Import(PlanTestSupport.Configuration.class)
public abstract class PlanTestSupport extends MembershipTestSupport {

    @Autowired
    protected FakeAi ai;

    @Autowired
    protected BodyApi body;

    @BeforeEach
    void resetAi() {
        ai.reset();
    }

    @AfterEach
    void cleanUpPlans() {
        awaitIdle();
        jdbc.update("DELETE FROM plan_generation");
        jdbc.update("DELETE FROM workout_session");
        jdbc.update("DELETE FROM workout_plan");
        jdbc.update("DELETE FROM training_profile");
        jdbc.update("DELETE FROM body_assessment");
        jdbc.update("DELETE FROM body_metric");
        jdbc.update("DELETE FROM consent_record");
        jdbc.update("DELETE FROM gym_closure");
        jdbc.update("UPDATE exercise SET status = 'PUBLISHED' WHERE status = 'ARCHIVED'");
    }

    /** Có gói đang hiệu lực và chỉ số cơ thể bình thường, chưa có hồ sơ tập. */
    protected Person measuredMember(String name) throws Exception {
        Person person = member(name);
        membership(person, packageOf(90, 1_000_000, 0), "ACTIVE", TODAY, TODAY.plusDays(89));
        measure(person, "60");
        return person;
    }

    /** Thêm hồ sơ: giảm mỡ, mới bắt đầu, thứ Hai, Tư, Sáu, 60 phút. */
    protected Person readyMember(String name) throws Exception {
        Person person = measuredMember(name);
        save(person, profile()).andExpect(status().isOk());
        return person;
    }

    protected void measure(Person person, String weightKg) {
        body.recordMetric(person.memberId(),
                BodyMeasurement.of(clock.instant(), new BigDecimal(weightKg), new BigDecimal("165")));
    }

    /** Gắn PT Minh vào gói đang hiệu lực. Trả về {@code trainer.id}. */
    protected long withTrainer(Person person) {
        long trainerId = trainer("minh", 20);
        assignment(person, trainerId, jdbc.queryForObject(
                "SELECT id FROM membership WHERE member_id = ? AND status = 'ACTIVE'", Long.class, person.memberId()));
        return trainerId;
    }

    protected Map<String, Object> profile() {
        return new HashMap<>(Map.of(
                "goalId", goal("FAT_LOSS"),
                "level", "BEGINNER",
                "availableDays", List.of(1, 3, 5),
                "maxSessionMinutes", 60,
                "injuredRegions", List.of(),
                "focusMuscleGroupIds", List.of()));
    }

    protected Map<String, Object> profile(String field, Object value) {
        Map<String, Object> profile = profile();
        profile.put(field, value);
        return profile;
    }

    protected long goal(String code) {
        return jdbc.queryForObject("SELECT id FROM training_goal WHERE code = ?", Long.class, code);
    }

    protected long split(String code) {
        return jdbc.queryForObject("SELECT id FROM workout_split WHERE code = ?", Long.class, code);
    }

    protected ResultActions save(Person person, Map<String, Object> profile) throws Exception {
        return mockMvc.perform(MockMvcRequestBuilders.put("/api/me/training-profile").header("Authorization", person.bearer())
                .contentType(MediaType.APPLICATION_JSON).content(TestAccounts.json(profile)));
    }

    protected ResultActions fetch(Person person, String path) throws Exception {
        return mockMvc.perform(get(path).header("Authorization", person.bearer()));
    }

    protected ResultActions generate(Person person, String body) throws Exception {
        return mockMvc.perform(post("/api/me/workout-plans/generations").header("Authorization", person.bearer())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions apply(Person person, long planId) throws Exception {
        return apply(person, planId, "{\"disclaimerAccepted\": true}");
    }

    protected ResultActions apply(Person person, long planId, String body) throws Exception {
        return mockMvc.perform(post("/api/me/workout-plans/{id}/apply", planId)
                .header("Authorization", person.bearer())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** Tạo bản nháp qua API rồi chờ luồng nền. Trả về mã kế hoạch. */
    protected long draft(Person person) throws Exception {
        long generationId = idOf(generate(person, "{}").andExpect(status().isAccepted()));
        Map<String, Object> done = await(person, generationId);
        assertThat(done).containsEntry("status", "SUCCEEDED");
        return ((Number) done.get("workoutPlanId")).longValue();
    }

    /** Hỏi trạng thái như ứng dụng, tới khi xong. */
    protected Map<String, Object> await(Person person, long generationId) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (true) {
            Map<String, Object> view = JsonPath.read(fetch(person, "/api/me/plan-generations/" + generationId)
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$");
            if (!List.of("QUEUED", "RUNNING").contains(view.get("status"))) {
                return view;
            }
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Yêu cầu chưa xong: " + view);
            }
            Thread.sleep(20);
        }
    }

    /** Hội viên có PT Minh và một kế hoạch đang chờ Minh duyệt. Trả về mã kế hoạch. */
    protected long submitted(Person person) throws Exception {
        long planId = draft(person);
        apply(person, planId).andExpect(status().isOk());
        assertThat(planStatus(planId)).isEqualTo("PENDING_REVIEW");
        return planId;
    }

    /** Bản sửa giống hệt kế hoạch đang lưu, ở dạng gửi lên API. */
    protected Map<String, Object> editOf(String trainerBearer, long planId) throws Exception {
        Map<String, Object> detail = JsonPath.read(mockMvc.perform(
                        get("/api/trainer/workout-plans/{id}", planId).header("Authorization", trainerBearer))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$");
        List<Map<String, Object>> sessions = JsonPath.read(detail, "$.plan.sessions");
        return new HashMap<>(Map.of("splitId", detail.get("splitId"), "sessions", new ArrayList<>(sessions.stream()
                .map(session -> new HashMap<>(Map.of(
                        "templateId", session.get("templateId"),
                        "dayOfWeek", session.get("dayOfWeek"),
                        "exercises", new ArrayList<>(JsonPath.<List<Map<String, Object>>>read(session, "$.exercises")
                                .stream().map(PlanTestSupport::editOfExercise).toList()))))
                .toList())));
    }

    private static Map<String, Object> editOfExercise(Map<String, Object> item) {
        Map<String, Object> edited = new HashMap<>();
        edited.put("exerciseId", JsonPath.<Object>read(item, "$.exercise.id"));
        for (String field : List.of("sets", "repMin", "repMax", "durationSeconds", "restSeconds", "overrideReason")) {
            edited.put(field, item.get(field));
        }
        return edited;
    }

    @SuppressWarnings("unchecked")
    protected static List<Map<String, Object>> sessionsIn(Map<String, Object> edit) {
        return (List<Map<String, Object>>) edit.get("sessions");
    }

    @SuppressWarnings("unchecked")
    protected static List<Map<String, Object>> exercisesIn(Map<String, Object> edit, int session) {
        return (List<Map<String, Object>>) sessionsIn(edit).get(session).get("exercises");
    }

    protected ResultActions put(String bearer, long planId, Map<String, Object> edit) throws Exception {
        return mockMvc.perform(MockMvcRequestBuilders.put("/api/trainer/workout-plans/{id}", planId)
                .header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(TestAccounts.json(edit)));
    }

    protected ResultActions approve(String bearer, long planId) throws Exception {
        return mockMvc.perform(post("/api/trainer/workout-plans/{id}/approve", planId).header("Authorization", bearer));
    }

    protected ResultActions reject(String bearer, long planId, String reason) throws Exception {
        return mockMvc.perform(post("/api/trainer/workout-plans/{id}/reject", planId).header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(TestAccounts.json(Map.of("reason", reason))));
    }

    private void awaitIdle() {
        ai.reset();
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (jdbc.queryForObject("SELECT count(*) FROM plan_generation WHERE status = 'RUNNING'", Integer.class) > 0
                && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
    }

    protected String planStatus(long planId) {
        return jdbc.queryForObject("SELECT status FROM workout_plan WHERE id = ?", String.class, planId);
    }

    /** Buổi thật của kế hoạch, dạng {@code "ngày trạng thái[ gốc ngày gốc]"}, theo ngày. */
    protected List<String> sessionsOf(long planId) {
        return jdbc.query("""
                SELECT scheduled_date, status, original_date FROM workout_session WHERE plan_id = ?
                ORDER BY scheduled_date, status""", (row, i) -> {
            LocalDate date = row.getObject(1, LocalDate.class);
            LocalDate original = row.getObject(3, LocalDate.class);
            return date + " " + row.getString(2) + (date.equals(original) ? "" : " gốc " + original);
        }, planId);
    }

    /** Thứ của các buổi mẫu, theo thứ tự buổi. */
    protected List<Integer> daysOf(long planId) {
        return jdbc.queryForList("SELECT day_of_week FROM workout_plan_session WHERE plan_id = ? ORDER BY session_order",
                Integer.class, planId);
    }

    /** Đóng vai Gemini. Mặc định trả một kế hoạch hợp lệ. */
    public static class FakeAi implements AiPlanPort {

        public final List<ExerciseSelectionRequest> requests = new CopyOnWriteArrayList<>();
        public final List<List<PlanViolation>> previousErrors = new CopyOnWriteArrayList<>();
        private volatile Answer answer;

        public void answer(Answer next) {
            answer = next;
        }

        void reset() {
            requests.clear();
            previousErrors.clear();
            answer = FakeAi::valid;
        }

        public static List<List<SelectedExercise>> valid(ExerciseSelectionRequest request) {
            return RuleBasedExerciseSelector.select(request).sessions();
        }

        @Override
        public List<List<SelectedExercise>> selectExercises(
                ExerciseSelectionRequest request, Names names, List<PlanViolation> violations) {
            requests.add(request);
            previousErrors.add(violations);
            try {
                return answer.to(request);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }

        @Override
        public Engine engine() {
            return new Engine("GIA", "mo-hinh-gia");
        }

        /** Cách trả lời của một lần gọi. */
        public interface Answer {

            List<List<SelectedExercise>> to(ExerciseSelectionRequest request) throws InterruptedException;
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Configuration {

        @Bean
        @Primary
        FakeAi fakeAi() {
            return new FakeAi();
        }
    }
}

package com.gym.exercise.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.exercise.ExerciseReviewed;
import com.gym.exercise.ExerciseTestSupport;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.support.TransactionTemplate;

/** UC-EXE-04. */
@RecordApplicationEvents
class ExerciseReviewTests extends ExerciseTestSupport {

    @Autowired
    private ApplicationEvents published;

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void duyetThiCongKhai() throws Exception {
        var created = pending("Zeta");
        long id = exerciseId(created);

        approve(id, submittedAt(created)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.reviewNote").value(nullValue()))
                .andExpect(jsonPath("$.reviewedAt").isNotEmpty());

        fetch(lan, "/api/exercises/{id}", id).andExpect(status().isOk());
        assertThat(audit()).containsExactly("EXERCISE_APPROVED");
        assertThat(published.stream(ExerciseReviewed.class)).singleElement()
                .satisfies(event -> assertThat(event.approved()).isTrue());
    }

    @Test
    void tuChoiPhaiCoLyDoVaBaiVeNhap() throws Exception {
        long id = exerciseId(pending("Zeta"));

        for (String reason : List.of("", "  ", "ab", "a".repeat(256))) {
            reject(id, reason).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("reason"));
        }
        send(post("/api/exercises/{id}/reject", id), admin, Map.of()).andExpect(status().isBadRequest());
        assertThat(statusOfExercise(id)).isEqualTo("PENDING_REVIEW");

        reject(id, "  Thiếu mô tả nhịp thở ").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));

        fetch(minh, "/api/managed-exercises")
                .andExpect(jsonPath("$.items[0].status").value("DRAFT"))
                .andExpect(jsonPath("$.items[0].reviewNote").value("Thiếu mô tả nhịp thở"))
                .andExpect(jsonPath("$.items[0].canEdit").value(true));
        assertThat(jdbc.queryForObject("SELECT detail->>'reason' FROM audit_log", String.class))
                .isEqualTo("Thiếu mô tả nhịp thở");
        assertThat(published.stream(ExerciseReviewed.class)).singleElement()
                .satisfies(event -> assertThat(event.rejectReason()).isEqualTo("Thiếu mô tả nhịp thở"));

        clock.set(TODAY + "T10:00:00");
        String resent = submittedAt(update(minh, id, Map.of("name", "Zeta", "nameVi", "Zeta vi", "submit", true)));
        approve(id, resent).andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.reviewNote").value(nullValue()));
    }

    /** Thu hồi làm ở T2-13 nên đặt trạng thái thẳng trong CSDL. */
    @Test
    void baiDaThuHoiThiKhongDuyetDuoc() throws Exception {
        var created = pending("Zeta");
        long id = exerciseId(created);
        jdbc.update("UPDATE exercise SET status = 'DRAFT' WHERE id = ?", id);

        approve(id, submittedAt(created)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXERCISE_STATE_CHANGED"));
        reject(id, "Không còn chờ duyệt").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXERCISE_STATE_CHANGED"));
        assertThat(statusOfExercise(id)).isEqualTo("DRAFT");
        assertThat(audit()).isEmpty();
        assertThat(published.stream(ExerciseReviewed.class)).isEmpty();
    }

    /** Huấn luyện viên sửa trong lúc Admin đang đọc: Admin phải đọc lại bản mới. */
    @Test
    void chiDuyetDuocBanDaXem() throws Exception {
        var created = pending("Zeta");
        long id = exerciseId(created);
        clock.set(TODAY + "T09:05:00.123456789");

        String latest = submittedAt(update(minh, id, Map.of("name", "Zeta", "nameVi", "Zeta vi", "perSide", true))
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW")));

        assertThat(latest).isEqualTo(TODAY + "T02:05:00.123456Z");
        approve(id, submittedAt(created)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXERCISE_STATE_CHANGED"));
        approve(id, latest).andExpect(status().isOk());
    }

    /** Giờ có tới nano giây còn CSDL giữ micro giây: bài vừa tạo vẫn duyệt được bằng số trong phản hồi. */
    @Test
    void phienBanKhongLechViLamTron() throws Exception {
        clock.set(TODAY + "T09:00:00.987654999");
        var created = pending("Zeta");
        approve(exerciseId(created), submittedAt(created)).andExpect(status().isOk());
    }

    @Test
    void adminSuaBaiChoDuyetPhaiDungBanDangThay() throws Exception {
        var created = pending("Zeta");
        long id = exerciseId(created);
        clock.set(TODAY + "T09:05:00");
        String latest = submittedAt(update(minh, id, Map.of("name", "Zeta", "nameVi", "Zeta vi", "perSide", true)));
        Map<String, Object> edit = Map.of("name", "Zeta", "nameVi", "Zeta vi", "instructions", "Admin sửa");

        update(admin, id, edit).andExpect(status().isConflict());
        update(admin, id, with(edit, submittedAt(created))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXERCISE_STATE_CHANGED"));
        assertThat(jdbc.queryForObject("SELECT per_side FROM exercise WHERE id = ?", Boolean.class, id)).isTrue();
        assertThat(audit()).isEmpty();

        clock.set(TODAY + "T09:10:00");
        update(admin, id, with(edit, latest)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.submittedAt").value(latest))
                .andExpect(jsonPath("$.detail.instructions").value("Admin sửa"));
        assertThat(audit()).containsExactly("EXERCISE_UPDATED");
    }

    private static Map<String, Object> with(Map<String, Object> edit, String seen) {
        Map<String, Object> fields = new HashMap<>(edit);
        fields.put("submittedAt", seen);
        return fields;
    }

    @Test
    void adminSuaBaiDaCongKhaiKhongDoiTrangThai() throws Exception {
        long id = exerciseId(create(admin, Map.of()));
        update(admin, id, Map.of("videoSource", "YOUTUBE", "videoUrl", "https://youtu.be/abcdefghijk"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.detail.summary.hasVideo").value(true));
        long draft = exerciseId(create(minh, Map.of("name", "Omega", "nameVi", "Omega vi")));
        update(admin, draft, Map.of("name", "Omega", "nameVi", "Omega vi", "submit", true))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void baiChoLauNhatDungDau() throws Exception {
        long first = exerciseId(pending("Zeta 1"));
        clock.set(TODAY + "T09:01:00");
        long second = exerciseId(pending("Zeta 2"));
        clock.set(TODAY + "T09:02:00");
        create(minh, Map.of("name", "Zeta 3", "nameVi", "Zeta 3 vi"));

        fetch(admin, "/api/managed-exercises?status=PENDING_REVIEW")
                .andExpect(jsonPath("$.items[*].detail.summary.id").value(contains((int) first, (int) second)));
        fetch(admin, "/api/managed-exercises?q=zeta")
                .andExpect(jsonPath("$.items[*].detail.summary.name").value(contains("Zeta 1", "Zeta 2", "Zeta 3")));

        update(minh, first, Map.of("name", "Zeta 1", "nameVi", "Zeta 1 vi")).andExpect(status().isOk());
        fetch(admin, "/api/managed-exercises?status=PENDING_REVIEW")
                .andExpect(jsonPath("$.items[*].detail.summary.id").value(contains((int) second, (int) first)));
    }

    @Test
    void haiAdminXuLyCungLucThiChiMotNguoiThanhCong() throws Exception {
        for (int round = 0; round < 5; round++) {
            var created = pending("Zeta " + round);
            long id = exerciseId(created);
            String seen = submittedAt(created);

            List<Integer> codes = together(
                    () -> approve(id, seen).andReturn().getResponse().getStatus(),
                    () -> reject(id, "Chưa đạt yêu cầu").andReturn().getResponse().getStatus());

            assertThat(codes).containsExactlyInAnyOrder(200, 409);
            assertThat(statusOfExercise(id)).isEqualTo(codes.getFirst() == 200 ? "PUBLISHED" : "DRAFT");
        }
        assertThat(audit()).hasSize(5);
    }

    /** Dòng bài đang bị giữ thì lệnh duyệt phải chờ rồi đọc lại, không duyệt theo dữ liệu cũ. */
    @Test
    @Timeout(30)
    void duyetPhaiChoNguoiDangSua() throws Exception {
        var created = pending("Zeta");
        long id = exerciseId(created);
        String seen = submittedAt(created);

        CompletableFuture<Integer> approval = transaction.execute(tx -> {
            jdbc.update("UPDATE exercise SET submitted_at = submitted_at + interval '1 second' WHERE id = ?", id);
            CompletableFuture<Integer> waiting = CompletableFuture.supplyAsync(() -> {
                try {
                    return approve(id, seen).andReturn().getResponse().getStatus();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });
            while (jdbc.queryForObject("SELECT count(*) FROM pg_locks WHERE NOT granted", Integer.class) == 0) {
                assertThat(waiting).isNotDone();
                Thread.onSpinWait();
            }
            return waiting;
        });

        assertThat(approval.get(20, TimeUnit.SECONDS)).isEqualTo(409);
        assertThat(statusOfExercise(id)).isEqualTo("PENDING_REVIEW");
    }

    @Test
    void chiAdminDuyetDuoc() throws Exception {
        var created = pending("Zeta");
        long id = exerciseId(created);
        for (String bearer : List.of(minh, lan, member("ha").bearer())) {
            send(post("/api/exercises/{id}/approve", id), bearer, Map.of("submittedAt", submittedAt(created)))
                    .andExpect(status().isForbidden());
            send(post("/api/exercises/{id}/reject", id), bearer, Map.of("reason", "Không đạt"))
                    .andExpect(status().isForbidden());
        }
        approve(999_999_999, submittedAt(created)).andExpect(status().isNotFound());
        reject(999_999_999, "Không có").andExpect(status().isNotFound());
        send(post("/api/exercises/{id}/approve", id), admin, Map.of()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("submittedAt"));
    }
}

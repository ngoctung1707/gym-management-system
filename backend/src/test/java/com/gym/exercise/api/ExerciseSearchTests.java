package com.gym.exercise.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.exercise.ExerciseTestSupport;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

/** UC-EXE-01, trên 92 bài của danh mục. */
class ExerciseSearchTests extends ExerciseTestSupport {

    private String ha;

    @BeforeEach
    void prepareMember() throws Exception {
        ha = member("ha").bearer();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Gánh tạ đòn", "ganh ta don", "GÁNH TẠ ĐÒN", "  gánh   tạ  đòn "})
    void timTenTiengVietCoDauVaKhongDau(String q) throws Exception {
        search("q", q)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].name").value(contains("Barbell Back Squat", "Front Squat")))
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void dauTachRoiChuVanTimDuoc() throws Exception {
        search("q", Normalizer.normalize("Gánh tạ đòn", Normalizer.Form.NFD))
                .andExpect(jsonPath("$.totalItems").value(2));
    }

    @Test
    void timTenTiengAnhVaKyTuDacBietKhongPhaiMau() throws Exception {
        search("q", "goblet").andExpect(jsonPath("$.items[*].name").value(contains("Goblet Squat")));
        for (String q : List.of("%", "_", "\\", "' OR 1=1", "không có bài này")) {
            search("q", q).andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0))
                    .andExpect(jsonPath("$.items").isEmpty());
        }
        search("q", "   ").andExpect(jsonPath("$.totalItems").value(92));
    }

    /** Bước ngồi xổm có mông là cơ chính ở bài này và cơ phụ ở bài kia: chỉ xét cơ chính. */
    @Test
    void locNhomCoChiXetCoChinh() throws Exception {
        search("muscleGroup", "GLUTES", "q", "squat")
                .andExpect(jsonPath("$.items[*].name").value(hasItem("Barbell Back Squat")))
                .andExpect(jsonPath("$.items[*].name").value(not(hasItem("Front Squat"))));
        search("muscleGroup", "KHONG_CO").andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void locTheoThietBiDoKhoVaLoaiBai() throws Exception {
        long dumbbell = equipment("Tạ đơn");
        search("equipmentId", String.valueOf(dumbbell), "size", "100")
                .andExpect(jsonPath("$.totalItems").value(usage("Tạ đơn")))
                .andExpect(jsonPath("$.items[*].equipmentNames").value(everyItem(hasItem("Tạ đơn"))));
        search("difficulty", "ADVANCED").andExpect(jsonPath("$.totalItems").value(6))
                .andExpect(jsonPath("$.items[*].difficulty").value(everyItem(is("ADVANCED"))));
        search("category", "HYBRID").andExpect(jsonPath("$.totalItems").value(6));
        search("category", "HYBRID", "difficulty", "ADVANCED", "muscleGroup", "BICEPS")
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void phanTrangTheoTenKhongTrungKhongSot() throws Exception {
        List<String> names = new ArrayList<>();
        for (int page = 0; page < 5; page++) {
            names.addAll(readNames(search("page", String.valueOf(page), "size", "20")
                    .andExpect(jsonPath("$.totalPages").value(5))));
        }
        assertThat(names).hasSize(92).doesNotHaveDuplicates()
                .isSortedAccordingTo(Comparator.comparing(name -> name.charAt(0)));
    }

    @ParameterizedTest
    @CsvSource({"size, 0", "size, 101", "page, -1", "difficulty, HARD", "muscleGroup, a'b", "equipmentId, x"})
    void thamSoSaiBaoDungTruong(String name, String value) throws Exception {
        search(name, value).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(name));
    }

    @Test
    void chiTietDuThongTin() throws Exception {
        long id = exerciseId(create(admin, Map.of(
                "primaryMuscleIds", List.of(muscle("SHOULDERS"), muscle("CHEST")),
                "contraindications", List.of("WRIST", "NECK"),
                "videoSource", "YOUTUBE", "videoUrl", "https://youtu.be/abcdefghijk?t=5"))
                .andExpect(status().isCreated()));

        fetch(ha, "/api/exercises/{id}", id).andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.name").value("Zeta Press"))
                .andExpect(jsonPath("$.summary.nameVi").value("Đẩy Zeta"))
                .andExpect(jsonPath("$.summary.primaryMuscles[*].name").value(contains("Ngực", "Vai")))
                .andExpect(jsonPath("$.summary.equipmentNames").value(contains("Tạ đơn")))
                .andExpect(jsonPath("$.summary.hasVideo").value(true))
                .andExpect(jsonPath("$.summary.isFavorite").value(false))
                .andExpect(jsonPath("$.summary.imageUrl").value(nullValue()))
                .andExpect(jsonPath("$.instructions").value("Đứng thẳng.\nĐẩy lên."))
                .andExpect(jsonPath("$.secondaryMuscles[*].code").value(contains("TRICEPS")))
                .andExpect(jsonPath("$.contraindications").value(contains("NECK", "WRIST")))
                .andExpect(jsonPath("$.videoSource").value("YOUTUBE"))
                .andExpect(jsonPath("$.videoUrl").value("https://www.youtube.com/watch?v=abcdefghijk"));
    }

    /** Hội viên không thấy bài nháp, chờ duyệt, đã ẩn; huấn luyện viên khác cũng vậy. */
    @ParameterizedTest
    @ValueSource(strings = {"DRAFT", "PENDING_REVIEW", "ARCHIVED"})
    void baiChuaCongKhaiKhongLotRaNgoai(String state) throws Exception {
        long id = exerciseId(create(minh, Map.of()));
        jdbc.update("""
                UPDATE exercise SET status = ?, submitted_at = now(), reviewed_by_id = created_by_id WHERE id = ?""",
                state, id);

        for (String stranger : List.of(ha, lan)) {
            fetch(stranger, "/api/exercises/{id}", id).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOT_FOUND"));
            fetch(stranger, "/api/exercises?q=zeta").andExpect(jsonPath("$.totalItems").value(0));
        }
        for (String allowed : List.of(minh, admin)) {
            fetch(allowed, "/api/exercises/{id}", id).andExpect(status().isOk());
            fetch(allowed, "/api/exercises?q=zeta").andExpect(jsonPath("$.totalItems").value(0));
        }
        fetch(ha, "/api/exercises/{id}", 999_999_999).andExpect(status().isNotFound());
    }

    @Test
    void danhMucNhomCoVaThietBi() throws Exception {
        create(minh, Map.of()).andExpect(status().isCreated());
        jdbc.update("UPDATE equipment SET deleted_at = now() WHERE name = 'Giàn squat'");

        fetch(ha, "/api/muscle-groups").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(11))
                .andExpect(jsonPath("$[0].code").value("CHEST"))
                .andExpect(jsonPath("$[0].name").value("Ngực"))
                .andExpect(jsonPath("$[0].sortOrder").doesNotExist());
        // Bài nháp dùng tạ đơn vừa tạo không được đếm.
        fetch(ha, "/api/equipment").andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name").value(not(hasItem("Giàn squat"))))
                .andExpect(jsonPath("$[?(@.name == 'Tạ đơn')].exerciseCount").value(contains(usage("Tạ đơn"))));
    }

    @Test
    void chuaCoBaiYeuThich() throws Exception {
        search("favorite", "true").andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
        search("favorite", "false").andExpect(jsonPath("$.totalItems").value(92));
    }

    @Test
    void phaiDangNhap() throws Exception {
        for (String path : List.of("/api/exercises", "/api/exercises/1", "/api/muscle-groups", "/api/equipment")) {
            mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
    }

    private ResultActions search(String... params) throws Exception {
        var request = get("/api/exercises").header("Authorization", ha);
        for (int i = 0; i < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        return mockMvc.perform(request);
    }

    private static List<String> readNames(ResultActions result) throws Exception {
        @SuppressWarnings("unchecked")
        List<String> names = (List<String>) read(result, "$.items[*].name");
        return names;
    }

    private int usage(String equipment) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM exercise_equipment q JOIN equipment t ON t.id = q.equipment_id
                JOIN exercise e ON e.id = q.exercise_id AND e.status = 'PUBLISHED' WHERE t.name = ?""",
                Integer.class, equipment);
    }
}

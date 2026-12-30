package com.gym.exercise.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.config.FileCategory;
import com.gym.config.FileStorage;
import com.gym.exercise.ExerciseSubmitted;
import com.gym.exercise.ExerciseTestSupport;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/** UC-EXE-03 và phần sửa bài. */
@RecordApplicationEvents
class ExerciseAuthoringTests extends ExerciseTestSupport {

    @Autowired
    private FileStorage files;

    @Autowired
    private ApplicationEvents published;

    @Test
    void huanLuyenVienLuuNhapRoiGuiDuyet() throws Exception {
        long id = exerciseId(create(minh, Map.of("name", "  Zeta   Press "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.detail.summary.name").value("Zeta Press"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.createdByName").value("minh"))
                .andExpect(jsonPath("$.submittedAt").value(nullValue()))
                .andExpect(jsonPath("$.duplicateOf").isEmpty())
                .andExpect(jsonPath("$.canEdit").value(true)));
        assertThat(published.stream(ExerciseSubmitted.class)).isEmpty();

        update(minh, id, Map.of("submit", true)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.submittedAt").value(TODAY + "T02:00:00Z"));

        assertThat(published.stream(ExerciseSubmitted.class)).singleElement()
                .satisfies(event -> assertThat(event.exerciseId()).isEqualTo(id));
        assertThat(audit()).isEmpty();
        assertThat(jdbc.queryForObject("SELECT created_at::text FROM exercise WHERE id = ?", String.class, id))
                .startsWith(TODAY.toString());
    }

    @Test
    void guiDuyetNgayKhiDang() throws Exception {
        create(minh, Map.of("submit", true)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"));
        assertThat(published.stream(ExerciseSubmitted.class)).hasSize(1);
    }

    /** BR-35. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void adminDangThiCongKhaiNgay(boolean submit) throws Exception {
        create(admin, Map.of("submit", submit)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.reviewedByName").isNotEmpty())
                .andExpect(jsonPath("$.reviewedAt").isNotEmpty());

        fetch(minh, "/api/exercises?q=zeta").andExpect(jsonPath("$.totalItems").value(1));
        assertThat(audit()).containsExactly("EXERCISE_PUBLISHED");
        assertThat(published.stream(ExerciseSubmitted.class)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "name | null", "name | \"  \"", "nameVi | \"a\\u0000\"", "instructions | \"\"", "category | null",
        "difficulty | null", "impactLevel | null", "measurementType | null", "perSide | null",
        "primaryMuscleIds | []", "primaryMuscleIds | null", "primaryMuscleIds | [999999]",
        "secondaryMuscleIds | null", "secondaryMuscleIds | [999999]", "contraindications | null",
        "equipmentIds | null", "equipmentIds | [999999]", "mechanic | null", "submit | null",
        "confirmDuplicateName | null"
    })
    void duLieuSaiBaoDungTruong(String field, String json) throws Exception {
        long id = exerciseId(create(minh, Map.of()));
        Map<String, Object> fields = exercise(Map.of("name", "Khác", "nameVi", "Tên khác"));
        fields.put(field, "@@");
        String body = TestAccounts.json(fields).replace("\"@@\"", json);

        for (var request : List.of(post("/api/exercises"), put("/api/exercises/{id}", id))) {
            mockMvc.perform(request.header("Authorization", minh)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
        }
    }

    @Test
    void thieuNhomCoChinhBaoRoVaGioiHanDoDai() throws Exception {
        create(minh, Map.of("primaryMuscleIds", List.of()))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Chọn ít nhất một nhóm cơ chính"));
        create(minh, Map.of("primaryMuscleIds", List.of(muscle("CHEST")), "secondaryMuscleIds", List.of(muscle("CHEST"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("secondaryMuscleIds"));
        for (var limit : Map.of("name", 160, "nameVi", 160, "instructions", 5_000).entrySet()) {
            create(minh, Map.of(limit.getKey(), "a".repeat(limit.getValue() + 1))).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0].field").value(limit.getKey()));
        }
        create(minh, Map.of("name", "ấ".repeat(160), "nameVi", "ộ".repeat(160), "instructions", "a".repeat(5_000)))
                .andExpect(status().isCreated());
    }

    /** Danh sách gửi lặp phần tử không được thành lỗi 500. */
    @Test
    void phanTuLapDuocGop() throws Exception {
        long chest = muscle("CHEST");
        create(minh, Map.of("primaryMuscleIds", List.of(chest, chest), "contraindications", List.of("KNEE", "KNEE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.detail.summary.primaryMuscles.length()").value(1));
    }

    @Test
    void baiKhongPhaiSucManhKhongCanLoaiDongTac() throws Exception {
        Map<String, Object> changes = new HashMap<>(Map.of("category", "CARDIO"));
        changes.put("mechanic", null);
        create(minh, changes).andExpect(status().isCreated())
                .andExpect(jsonPath("$.detail.summary.mechanic").value(nullValue()));
    }

    @Test
    void trungTenThiHoiLaiKemBaiTrung() throws Exception {
        int squat = jdbc.queryForObject("SELECT id FROM exercise WHERE name = 'Front Squat'", Integer.class);

        create(minh, Map.of("name", "FRONT  squat")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_NAME_UNCONFIRMED"))
                .andExpect(jsonPath("$.meta.duplicateOf[*].id").value(contains(squat)))
                .andExpect(jsonPath("$.meta.duplicateOf[*].name").value(contains("Front Squat")));
        // Trùng tên tiếng Việt, gõ không dấu.
        create(minh, Map.of("nameVi", "ganh ta don truoc vai")).andExpect(status().isConflict());

        create(minh, Map.of("name", "Front Squat", "confirmDuplicateName", true)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.duplicateOf[*].id").value(contains(squat)));
    }

    @Test
    void suaMaGiuTenThiKhongHoiLai() throws Exception {
        long id = exerciseId(create(minh, Map.of("name", "Front Squat", "confirmDuplicateName", true)));

        update(minh, id, Map.of("name", "Front Squat", "perSide", true)).andExpect(status().isOk())
                .andExpect(jsonPath("$.detail.perSide").value(true));
        update(minh, id, Map.of("name", "Leg Press")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_NAME_UNCONFIRMED"));
    }

    /** Bài chưa duyệt của người khác không được lộ qua cảnh báo trùng tên; Admin thì thấy. */
    @Test
    void trungTenKhongLoBaiCuaNguoiKhac() throws Exception {
        long mine = exerciseId(pending("Omega Row"));
        create(minh, Map.of("name", "Omega Curl", "nameVi", "Cuốn Omega")).andExpect(status().isCreated());
        clock.set(TODAY + "T09:01:00");

        long other = exerciseId(create(lan, Map.of("name", "Omega Row", "nameVi", "Kéo Omega", "submit", true))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.duplicateOf").isEmpty()));
        create(minh, Map.of("name", "omega row")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.meta.duplicateOf.length()").value(1))
                .andExpect(jsonPath("$.meta.duplicateOf[0].id").value(mine));

        fetch(admin, "/api/managed-exercises?q=omega row")
                .andExpect(jsonPath("$.items[0].duplicateOf[*].id").value(contains((int) other)))
                .andExpect(jsonPath("$.items[1].duplicateOf[*].id").value(contains((int) mine)));
        // Nháp của Minh thì cả Admin cũng không bị hỏi.
        create(admin, Map.of("name", "Omega Curl", "nameVi", "Bài khác")).andExpect(status().isCreated());
    }

    @ParameterizedTest
    @CsvSource({
        "YOUTUBE, https://vimeo.com/123", "YOUTUBE, exercises/00000000-0000-0000-0000-000000000000.mp4", "YOUTUBE,",
        ", https://youtu.be/abcdefghijk", "UPLOAD, https://youtu.be/abcdefghijk",
        "UPLOAD, exercises/00000000-0000-0000-0000-000000000000.mp4",
        "UPLOAD, chat/00000000-0000-0000-0000-000000000000.mp4", "UPLOAD, exercises/../../application.yaml",
        "UPLOAD, ../exercises/a.mp4", "UPLOAD, /api/files/exercises/a.mp4"
    })
    void videoSai(String source, String url) throws Exception {
        Map<String, Object> changes = new HashMap<>();
        changes.put("videoSource", source);
        changes.put("videoUrl", url);
        create(minh, changes).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("VIDEO_INVALID"));
    }

    @Test
    void tepPhaiCoThatVaDungLoai() throws Exception {
        String image = stored(FileCategory.EXERCISES, "jpg");
        String video = stored(FileCategory.EXERCISES, "mp4");
        String chatImage = stored(FileCategory.CHAT, "jpg");
        String chatVideo = stored(FileCategory.CHAT, "mp4");
        try {
            for (String wrong : List.of(video, chatImage, "exercises/../" + chatImage, "../" + image, "/etc/passwd",
                    "exercises/00000000-0000-0000-0000-000000000000.jpg")) {
                create(minh, Map.of("imagePath", wrong)).andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.fieldErrors[0].field").value("imagePath"));
            }
            for (String wrong : List.of(image, chatVideo)) {
                create(minh, Map.of("videoSource", "UPLOAD", "videoUrl", wrong))
                        .andExpect(status().isUnprocessableContent())
                        .andExpect(jsonPath("$.code").value("VIDEO_INVALID"));
            }
            create(minh, Map.of("imagePath", image, "videoSource", "UPLOAD", "videoUrl", video))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.detail.summary.imageUrl").value("/api/files/" + image))
                    .andExpect(jsonPath("$.detail.videoUrl").value("/api/files/" + video));
        } finally {
            Arrays.asList(image, video, chatImage, chatVideo).forEach(files::delete);
        }
    }

    private String stored(FileCategory category, String extension) {
        return files.save(category, extension, new ByteArrayInputStream(new byte[] {1}));
    }

    @Test
    void suaDuocMoiPhanCuaBai() throws Exception {
        long id = exerciseId(create(minh, Map.of()));

        // Cơ chính thành cơ phụ và ngược lại: khóa chính của bảng nối không có vai trò.
        update(minh, id, Map.of(
                "primaryMuscleIds", List.of(muscle("TRICEPS")), "secondaryMuscleIds", List.of(muscle("CHEST")),
                "contraindications", List.of("ELBOW"), "equipmentIds", List.of()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detail.summary.primaryMuscles[*].code").value(contains("TRICEPS")))
                .andExpect(jsonPath("$.detail.secondaryMuscles[*].code").value(contains("CHEST")));

        fetch(minh, "/api/exercises/{id}", id)
                .andExpect(jsonPath("$.summary.primaryMuscles[*].code").value(contains("TRICEPS")))
                .andExpect(jsonPath("$.secondaryMuscles[*].code").value(contains("CHEST")))
                .andExpect(jsonPath("$.contraindications").value(contains("ELBOW")))
                .andExpect(jsonPath("$.summary.equipmentNames").isEmpty());
    }

    /** Thiết bị bị gỡ sau khi đã gắn thì vẫn sửa được phần khác của bài, nhưng không gắn mới được. */
    @Test
    void thietBiDaGo() throws Exception {
        long id = exerciseId(create(minh, Map.of()));
        jdbc.update("UPDATE equipment SET deleted_at = now() WHERE name = 'Tạ đơn'");

        update(minh, id, Map.of("perSide", true)).andExpect(status().isOk())
                .andExpect(jsonPath("$.detail.summary.equipmentNames").value(contains("Tạ đơn")));
        create(minh, Map.of("name", "Khác", "nameVi", "Tên khác")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("equipmentIds"));
    }

    @Test
    void huanLuyenVienChiSuaBaiCuaMinhKhiChuaCongKhai() throws Exception {
        long id = exerciseId(create(minh, Map.of()));

        update(lan, id, Map.of()).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT updated_at = created_at FROM exercise WHERE id = ?", Boolean.class, id))
                .isTrue();

        jdbc.update("UPDATE exercise SET status = 'PUBLISHED', reviewed_by_id = created_by_id WHERE id = ?", id);
        update(minh, id, Map.of("perSide", true)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXERCISE_STATE_CHANGED"));
        fetch(minh, "/api/managed-exercises").andExpect(jsonPath("$.items[0].canEdit").value(false));
        // Bài của danh mục là của người khác.
        long squat = jdbc.queryForObject("SELECT id FROM exercise WHERE name = 'Front Squat'", Long.class);
        update(minh, squat, Map.of()).andExpect(status().isNotFound());
        update(minh, 999_999_999, Map.of()).andExpect(status().isNotFound());
    }

    @Test
    void danhSachCuaTungNguoi() throws Exception {
        long mine = exerciseId(create(minh, Map.of()));
        create(lan, Map.of("name", "Omega", "nameVi", "Ô mê ga"));

        fetch(minh, "/api/managed-exercises").andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].detail.summary.id").value(mine));
        fetch(minh, "/api/managed-exercises?mine=false&q=o me ga").andExpect(jsonPath("$.totalItems").value(0));
        fetch(admin, "/api/managed-exercises").andExpect(jsonPath("$.totalItems").value(94));
        fetch(admin, "/api/managed-exercises?mine=true").andExpect(jsonPath("$.totalItems").value(0));
        fetch(admin, "/api/managed-exercises?status=DRAFT").andExpect(jsonPath("$.totalItems").value(2));
        fetch(admin, "/api/managed-exercises?q=o me ga").andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void hoiVienKhongDangDuocBai() throws Exception {
        String ha = member("ha").bearer();
        create(ha, Map.of()).andExpect(status().isForbidden());
        update(ha, 1, Map.of()).andExpect(status().isForbidden());
        fetch(ha, "/api/managed-exercises").andExpect(status().isForbidden());
    }
}

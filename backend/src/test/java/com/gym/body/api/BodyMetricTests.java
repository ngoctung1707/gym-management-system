package com.gym.body.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.membership.MembershipTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** UC-BODY-02, 06, 07. Hội viên thử là nữ, hôm nay là 04/03/2030, 09:00. */
@ExtendWith(OutputCaptureExtension.class)
class BodyMetricTests extends MembershipTestSupport {

    private static final String DISCLAIMER = "Đánh giá này được tính tự động từ số liệu đã nhập, chỉ để tham khảo khi "
            + "chọn bài tập. Đây không phải chẩn đoán y tế và không thay thế tư vấn của bác sĩ hay huấn luyện viên. "
            + "Hãy dừng tập và nghỉ ngơi nếu thấy đau, chóng mặt hoặc khó thở.";

    @AfterEach
    void deleteMetrics() {
        jdbc.update("DELETE FROM body_assessment");
        jdbc.update("DELETE FROM body_metric");
        jdbc.update("UPDATE system_setting SET value = '30' WHERE key = 'body.bmi_high'");
        jdbc.update("UPDATE training_goal SET is_active = true");
    }

    @Test
    void chiCanCanNangVaChieuCao() throws Exception {
        Person ha = member("ha");
        clock.set("2030-03-04T09:15:42");

        create(ha, "\"weightKg\": 62.4, \"heightCm\": 165")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.metric.source").value("MANUAL"))
                .andExpect(jsonPath("$.metric.measuredAt").value("2030-03-04T02:15:00Z"))
                .andExpect(jsonPath("$.metric.weightKg").value(62.4))
                .andExpect(jsonPath("$.metric.heightCm").value(165))
                .andExpect(jsonPath("$.metric.bmi").value(22.9))
                .andExpect(jsonPath("$.metric.bodyFatPercent").value(nullValue()))
                .andExpect(jsonPath("$.metric.bodyFatMethod").value(nullValue()))
                .andExpect(jsonPath("$.assessment.assessedAt").value("2030-03-04T02:15:42Z"))
                .andExpect(jsonPath("$.assessment.bmi").value(22.9))
                .andExpect(jsonPath("$.assessment.maxImpactLevel").value("HIGH"))
                .andExpect(jsonPath("$.assessment.findings").isEmpty())
                .andExpect(jsonPath("$.assessment.suggestedGoals").isEmpty())
                .andExpect(jsonPath("$.assessment.suggestMeasure").value(false))
                .andExpect(jsonPath("$.assessment.disclaimer").value(DISCLAIMER))
                .andExpect(jsonPath("$.proposalCreated").value(false));

        assertThat(jdbc.queryForMap("SELECT member_id, source, created_at = ?::timestamptz AS clock FROM body_metric",
                        "2030-03-04T09:15:42+07:00"))
                .containsEntry("member_id", ha.memberId()).containsEntry("source", "MANUAL")
                .containsEntry("clock", true);
    }

    @Test
    void danhGiaLuuDungVaDocLaiDung() throws Exception {
        Person ha = member("ha");

        String saved = create(ha, """
                "weightKg": 61, "heightCm": 155, "bodyFatPercent": 35, "bodyFatMethod": "VISUAL_ESTIMATE",
                "skeletalMuscleMassKg": 20.55, "skeletalMusclePercentOfStandard": 85, "visceralFatLevel": 11,
                "bmrKcal": 1250""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assessment.maxImpactLevel").value("MODERATE"))
                .andExpect(jsonPath("$.assessment.findings[*].type")
                        .value(contains("HIGH_BODY_FAT", "HIGH_VISCERAL_FAT", "LOW_MUSCLE_MASS")))
                .andExpect(jsonPath("$.assessment.findings[*].basis").value(contains("ESTIMATED", "MEASURED", "MEASURED")))
                .andExpect(jsonPath("$.assessment.findings[0].measuredValue").value(35))
                .andExpect(jsonPath("$.assessment.findings[0].thresholdValue").value(32))
                .andExpect(jsonPath("$.assessment.findings[*].effect").value(contains(
                        "Kế hoạch tập không dùng bài va đập cao", "Không hạn chế bài tập", "Không hạn chế bài tập")))
                .andExpect(jsonPath("$.assessment.suggestedGoals[*].code")
                        .value(contains("FAT_LOSS", "MUSCLE_GAIN", "RECOMPOSITION", "ENDURANCE")))
                .andExpect(jsonPath("$.assessment.suggestedGoals[0].name").value("Giảm mỡ"))
                .andExpect(jsonPath("$.assessment.suggestMeasure").value(true))
                .andReturn().getResponse().getContentAsString();

        String read = assessment(ha).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<Map<String, Object>>read(read, "$")).isEqualTo(JsonPath.read(saved, "$.assessment"));
        String list = list(ha, "").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<List<Object>>read(list, "$")).containsExactly(JsonPath.<Object>read(saved, "$.metric"));
        assertThat(jdbc.queryForList("SELECT basis FROM body_assessment_finding ORDER BY type", String.class))
                .containsExactly("ESTIMATED", "MEASURED", "MEASURED");
    }

    @Test
    void moCaoNhungNheCanThiKhongHanChe() throws Exception {
        create(member("ha"), "\"weightKg\": 52, \"heightCm\": 160, \"bodyFatPercent\": 33, \"bodyFatMethod\": \"DEVICE\"")
                .andExpect(jsonPath("$.assessment.maxImpactLevel").value("HIGH"))
                .andExpect(jsonPath("$.assessment.findings[0].effect").value("Không hạn chế bài tập"))
                .andExpect(jsonPath("$.assessment.suggestedGoals[*].code").value(contains("RECOMPOSITION")));
    }

    @Test
    void thieuHaiSoBatBuocThiLoiTungO() throws Exception {
        create(member("ha"), "\"bodyFatPercent\": 20, \"bodyFatMethod\": \"DEVICE\"")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[*].field").value(containsInAnyOrder("weightKg", "heightCm")));
        assertNothingSaved();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "weightKg | 19.99", "weightKg | 400.01", "heightCm | 99.9", "heightCm | 250.1",
        "bodyFatPercent | 0.9", "bodyFatPercent | 75.04", "bodyFatMethod | null", "bodyFatMethod | \"CAN\"",
        "bodyFatPercent | null", "bodyFatReferenceId | 1",
        "skeletalMuscleMassKg | 0.001", "skeletalMuscleMassKg | 1000", "skeletalMusclePercentOfStandard | 0.04",
        "skeletalMusclePercentOfStandard | 10000", "visceralFatLevel | -0.1", "visceralFatLevel | 1000",
        "visceralFatLevel | 1e-999999999", "weightKg | 1e999999999",
        "bmrKcal | 499", "bmrKcal | 5001", "weightKg | \"nặng\"",
        "measuredAt | \"hôm nay\"", "measuredAt | \"1999-12-31T23:59:00+07:00\"",
        "measuredAt | \"-999999999-01-01T00:00:00Z\""
    })
    void soNgoaiKhoangThiLoiDungO(String field, String value) throws Exception {
        Map<String, String> fields = new java.util.LinkedHashMap<>(Map.of(
                "weightKg", "62", "heightCm", "165", "bodyFatPercent", "25", "bodyFatMethod", "\"DEVICE\""));
        fields.put(field, value);

        create(member("ha"), body(fields))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(1))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
        assertNothingSaved();
    }

    /** Hai đầu của mọi khoảng đều lưu được, không tràn cột. */
    @ParameterizedTest
    @ValueSource(strings = {
        "\"weightKg\": 20, \"heightCm\": 250, \"bodyFatPercent\": 1, \"bodyFatMethod\": \"INBODY\", "
                + "\"skeletalMuscleMassKg\": 0.01, \"skeletalMusclePercentOfStandard\": 0.1, \"visceralFatLevel\": 0, "
                + "\"bmrKcal\": 500, \"measuredAt\": \"2000-01-01T00:00:00+07:00\"",
        "\"weightKg\": 400, \"heightCm\": 100, \"bodyFatPercent\": 75, \"bodyFatMethod\": \"INBODY\", "
                + "\"skeletalMuscleMassKg\": 999.99, \"skeletalMusclePercentOfStandard\": 9999.9, "
                + "\"visceralFatLevel\": 999.9, \"bmrKcal\": 5000, \"measuredAt\": \"2030-03-04T09:00:00+07:00\""
    })
    void haiDauCuaKhoangLuuDuoc(String fields) throws Exception {
        create(member("ha"), fields).andExpect(status().isCreated());
    }

    @Test
    void soNhieuChuSoLeDuocLamTronGiongNhauOMoiNoi() throws Exception {
        Person ha = member("ha");

        create(ha, "\"weightKg\": 62.455, \"heightCm\": 165.04, \"bodyFatPercent\": 31.95, \"bodyFatMethod\": \"DEVICE\"")
                .andExpect(jsonPath("$.metric.weightKg").value(62.46))
                .andExpect(jsonPath("$.metric.heightCm").value(165))
                .andExpect(jsonPath("$.metric.bodyFatPercent").value(32))
                .andExpect(jsonPath("$.assessment.findings[0].type").value("HIGH_BODY_FAT"));
        list(ha, "").andExpect(jsonPath("$[0].weightKg").value(62.46));
    }

    @Test
    void thoiDiemTuongLaiThiTuChoi() throws Exception {
        Person ha = member("ha");

        create(ha, at("2030-03-04T09:01:00+07:00", 62)).andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("FUTURE_DATE"));
        create(ha, at("+999999999-12-31T00:00:00Z", 62)).andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("FUTURE_DATE"));
        assertNothingSaved();
    }

    @Test
    void cungPhutThiTrungSangPhutSauThiDuoc() throws Exception {
        Person ha = member("ha");
        clock.set("2030-03-04T09:15:05");
        create(ha, weight(62)).andExpect(status().isCreated());
        clock.set("2030-03-04T09:15:59");

        create(ha, weight(63)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_MEASUREMENT"));
        // Hội viên khác đo cùng lúc thì không liên quan.
        create(member("an"), weight(63)).andExpect(status().isCreated());
        clock.set("2030-03-04T09:16:00");
        create(ha, weight(63)).andExpect(status().isCreated());

        list(ha, "").andExpect(jsonPath("$[*].weightKg").value(contains(63, 62)));
    }

    /** Đánh giá theo lần đo mới nhất, và đọc lại ra đúng số đó dù vừa lưu một lần đo cũ. */
    @Test
    void nhapBuLanDoCuVanDanhGiaTheoLanMoiNhat() throws Exception {
        Person ha = member("ha");
        create(ha, at("2030-03-03T18:00:00+07:00", 62.4)).andExpect(status().isCreated());

        create(ha, at("2030-01-05T18:00:00+07:00", 95))
                .andExpect(jsonPath("$.metric.bmi").value(34.9))
                .andExpect(jsonPath("$.assessment.bmi").value(22.9))
                .andExpect(jsonPath("$.assessment.maxImpactLevel").value("HIGH"));

        assessment(ha).andExpect(jsonPath("$.bmi").value(22.9)).andExpect(jsonPath("$.findings").isEmpty());
        list(ha, "").andExpect(jsonPath("$[*].weightKg").value(contains(62.4, 95)));
    }

    /** Theo id, không theo giờ đánh giá: đồng hồ demo có thể lùi lại. */
    @Test
    void danhGiaMoiNhatKhiDongHoLuiLai() throws Exception {
        Person ha = member("ha");
        clock.set("2030-06-01T09:00:00");
        create(ha, weight(95)).andExpect(jsonPath("$.assessment.maxImpactLevel").value("LOW"));
        clock.set("2030-03-04T09:00:00");

        // Lần đo ở "tương lai" bị bỏ qua ở cả danh sách lẫn đánh giá mới.
        list(ha, "").andExpect(jsonPath("$").isEmpty());
        assessment(ha).andExpect(status().isOk()).andExpect(jsonPath("$.bmi").value(34.9));
        create(ha, weight(62.4)).andExpect(jsonPath("$.assessment.bmi").value(22.9));

        assessment(ha).andExpect(jsonPath("$.bmi").value(22.9)).andExpect(jsonPath("$.maxImpactLevel").value("HIGH"));
        list(ha, "").andExpect(jsonPath("$[*].weightKg").value(contains(62.4)));
    }

    @Test
    void locTheoNgayVietNamTinhCaHaiDau() throws Exception {
        Person ha = member("ha");
        create(ha, at("2030-03-01T23:59:00+07:00", 61)).andExpect(status().isCreated());
        create(ha, at("2030-03-02T00:00:00+07:00", 62)).andExpect(status().isCreated());
        create(ha, at("2030-03-03T23:59:00+07:00", 63)).andExpect(status().isCreated());
        create(ha, at("2030-03-04T00:00:00+07:00", 64)).andExpect(status().isCreated());

        list(ha, "?from=2030-03-02&to=2030-03-03").andExpect(jsonPath("$[*].weightKg").value(contains(63, 62)));
        list(ha, "?from=2030-03-04").andExpect(jsonPath("$[*].weightKg").value(contains(64)));
        list(ha, "?to=2030-03-01").andExpect(jsonPath("$[*].weightKg").value(contains(61)));
        list(ha, "?from=2030-03-03&to=2030-03-02").andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        list(ha, "?to=%2B999999999-12-31").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
        list(ha, "?from=hom-qua").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("from"));
    }

    @Test
    void chuaCoLanDoNao() throws Exception {
        Person ha = member("ha");

        list(ha, "").andExpect(status().isOk()).andExpect(content().json("[]"));
        assessment(ha).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    /** Đánh giá giữ như lúc lưu; chỉ gợi ý đo lại thay đổi theo ngày xem. */
    @Test
    void quaChinMuoiNgayThiGoiYDoLai() throws Exception {
        Person ha = member("ha");
        create(ha, weight(95)).andExpect(status().isCreated());

        clock.set("2030-06-02T09:00:00");
        assessment(ha).andExpect(jsonPath("$.suggestMeasure").value(false));
        clock.set("2030-06-03T00:00:00");
        assessment(ha).andExpect(jsonPath("$.suggestMeasure").value(true))
                .andExpect(jsonPath("$.assessedAt").value("2030-03-04T02:00:00Z"))
                .andExpect(jsonPath("$.findings[0].type").value("HIGH_BMI"));
    }

    @Test
    void nguongLayTuThamSoVaChiTacDungTuLanNhapSau() throws Exception {
        Person ha = member("ha");
        create(ha, at("2030-03-03T09:00:00+07:00", 80)).andExpect(jsonPath("$.assessment.maxImpactLevel").value("HIGH"));
        jdbc.update("UPDATE system_setting SET value = '28.5' WHERE key = 'body.bmi_high'");

        assessment(ha).andExpect(jsonPath("$.maxImpactLevel").value("HIGH"));
        create(ha, weight(80))
                .andExpect(jsonPath("$.assessment.maxImpactLevel").value("LOW"))
                .andExpect(jsonPath("$.assessment.findings[0].thresholdValue").value(28.5));
    }

    @Test
    void mucTieuDaTatThiKhongGoiY() throws Exception {
        jdbc.update("UPDATE training_goal SET is_active = false WHERE code = 'FAT_LOSS'");

        create(member("ha"), weight(95)).andExpect(jsonPath("$.assessment.findings.length()").value(1))
                .andExpect(jsonPath("$.assessment.suggestedGoals").isEmpty());
    }

    @Test
    void khongThaySoLieuCuaNguoiKhac() throws Exception {
        Person ha = member("ha");
        Person an = member("an");
        create(ha, weight(95)).andExpect(status().isCreated());

        list(an, "?memberId=" + ha.memberId()).andExpect(content().json("[]"));
        assessment(an).andExpect(status().isNotFound());
        create(an, weight(62.4)).andExpect(jsonPath("$.assessment.bmi").value(22.9));
        assessment(ha).andExpect(jsonPath("$.bmi").value(34.9));
    }

    @Test
    void chiHoiVienDungDuoc() throws Exception {
        trainer("minh", 5);
        for (String bearer : List.of(admin(), accounts.bearer(mockMvc, "minh@gym.test"))) {
            mockMvc.perform(send(bearer, weight(62))).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/me/body-metrics").header("Authorization", bearer))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/me/body-assessment").header("Authorization", bearer))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/me/body-metrics")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/me/body-assessment")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/me/body-metrics").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        assertNothingSaved();
    }

    /** Người lưu sau phải thấy số của người lưu trước: đánh giá cuối luôn có cả hai. */
    @RepeatedTest(5)
    void haiLanLuuCungLucThiDanhGiaSauThayCaHai() throws Exception {
        Person ha = member("ha");
        Callable<Integer> bmi = () -> create(ha, at("2030-03-04T08:00:00+07:00", 95))
                .andReturn().getResponse().getStatus();
        Callable<Integer> fat = () -> create(ha, "\"measuredAt\": \"2030-03-01T08:00:00+07:00\", \"weightKg\": 62, "
                + "\"heightCm\": 165, \"bodyFatPercent\": 40, \"bodyFatMethod\": \"INBODY\"")
                .andReturn().getResponse().getStatus();

        assertThat(together(bmi, fat)).containsExactly(201, 201);

        assessment(ha).andExpect(jsonPath("$.bmi").value(34.9))
                .andExpect(jsonPath("$.findings[*].type").value(contains("HIGH_BMI", "HIGH_BODY_FAT")));
    }

    @RepeatedTest(3)
    void haiLanLuuCungThoiDiemThiMotLanDuoc() throws Exception {
        Person ha = member("ha");
        Callable<Integer> save = () -> create(ha, weight(62)).andReturn().getResponse().getStatus();

        assertThat(together(save, save)).containsExactlyInAnyOrder(201, 409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM body_assessment", Integer.class)).isOne();
    }

    /** Gồm cả yêu cầu bị từ chối: lỗi 400 không được kéo số liệu vào log. */
    @Test
    void khongGhiSoLieuVaoLog(CapturedOutput output) throws Exception {
        Person ha = member("ha");
        int before = output.getAll().length();

        create(ha, "\"weightKg\": 87.65, \"heightCm\": 171.3, \"bodyFatPercent\": 39.1, \"bodyFatMethod\": \"INBODY\"")
                .andExpect(status().isCreated());
        list(ha, "").andExpect(status().isOk());
        assessment(ha).andExpect(status().isOk());
        create(ha, "\"weightKg\": 587.65, \"heightCm\": 171.3").andExpect(status().isBadRequest());
        create(ha, "\"weightKg\": \"87.65kg\", \"heightCm\": 171.3").andExpect(status().isBadRequest());
        create(ha, "\"weightKg\": 87.65, \"heightCm\": 171.3, \"bodyFatPercent\": 39.1").andExpect(status().isBadRequest());
        create(ha, "\"weightKg\": 87.65, \"heightCm\": 171.3").andExpect(status().isConflict());

        // Giây trong dấu giờ của log có thể trùng với một chỉ số, ví dụ 00:49:29.973 và BMI 29.9.
        String log = output.getAll().substring(before).replaceAll("\\d{4}-\\d{2}-\\d{2}T\\S+", "");
        assertThat(log).contains("/api/me/body-metrics").doesNotContain("87.65").doesNotContain("171.3")
                .doesNotContain("39.1").doesNotContain("29.9");
        assertThat(new BodyMetricRequest(null, new java.math.BigDecimal("87.65"), null, null, null, null, null, null,
                null, null).toString()).doesNotContain("87.65");
    }

    private void assertNothingSaved() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM body_metric", Integer.class)).isZero();
    }

    private ResultActions create(Person person, String fields) throws Exception {
        return mockMvc.perform(send(person.bearer(), fields));
    }

    private static MockHttpServletRequestBuilder send(String bearer, String fields) {
        return post("/api/me/body-metrics").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("{" + fields + "}");
    }

    private ResultActions list(Person person, String query) throws Exception {
        return mockMvc.perform(get(java.net.URI.create("/api/me/body-metrics" + query))
                .header("Authorization", person.bearer()));
    }

    private ResultActions assessment(Person person) throws Exception {
        return mockMvc.perform(get("/api/me/body-assessment").header("Authorization", person.bearer()));
    }

    private static String weight(double kg) {
        return "\"weightKg\": " + kg + ", \"heightCm\": 165";
    }

    private static String at(String measuredAt, double kg) {
        return "\"measuredAt\": \"" + measuredAt + "\", " + weight(kg);
    }

    private static String body(Map<String, String> fields) {
        return String.join(", ",
                fields.entrySet().stream().map(e -> "\"" + e.getKey() + "\": " + e.getValue()).toList());
    }
}

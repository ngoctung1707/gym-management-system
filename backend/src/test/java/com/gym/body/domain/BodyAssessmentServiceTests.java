package com.gym.body.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.body.FindingType;
import com.gym.body.BodyFatMethod;
import com.gym.body.BodyMeasurement;
import com.gym.exercise.ImpactLevel;
import com.gym.identity.Gender;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Tag("algorithm")
class BodyAssessmentServiceTests {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 26);
    private static final JsonNode FILE = read();
    private static final AssessmentThresholds THRESHOLDS = thresholds();

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void quaHetCaKiemThu(String name, JsonNode input, JsonNode expected) {
        List<BodyMeasurement> measurements = new ArrayList<>();
        for (JsonNode metric : input.get("metrics")) {
            measurements.add(new BodyMeasurement(
                    startOf(LocalDate.parse(metric.get("measuredOn").asString())),
                    decimal(metric, "weightKg"), decimal(metric, "heightCm"), decimal(metric, "bodyFat"),
                    metric.has("method") ? BodyFatMethod.valueOf(metric.get("method").asString()) : null,
                    null, decimal(metric, "smmPercent"), decimal(metric, "visceralFat"), null));
        }

        BodyAssessmentResult result = new BodyAssessmentService(
                        Gender.valueOf(input.get("gender").asString()), THRESHOLDS,
                        LocalDate.parse(input.get("today").asString()), ZONE)
                .assess(measurements);

        assertThat(result.bmi()).isEqualByComparingTo(decimal(expected, "bmi"));
        assertThat(result.maxImpactLevel().name()).isEqualTo(expected.get("maxImpactLevel").asString());
        assertThat(result.suggestMeasure()).isEqualTo(expected.get("suggestMeasure").asBoolean());
        List<String> goals = new ArrayList<>();
        expected.get("suggestedGoals").forEach(goal -> goals.add(goal.asString()));
        assertThat(SuggestedGoals.of(result.maxImpactLevel(), result.findings())).containsExactlyElementsOf(goals);
        assertThat(result.findings()).hasSize(expected.get("findings").size());
        for (int i = 0; i < result.findings().size(); i++) {
            BodyAssessmentFinding actual = result.findings().get(i);
            JsonNode finding = expected.get("findings").get(i);
            assertThat(actual.type().name()).isEqualTo(finding.get("type").asString());
            assertThat(actual.measuredValue()).isEqualByComparingTo(decimal(finding, "measuredValue"));
            assertThat(actual.thresholdValue()).isEqualByComparingTo(decimal(finding, "thresholdValue"));
            assertThat(actual.basis().name()).isEqualTo(finding.get("basis").asString());
            assertThat(actual.measuredAt()).isEqualTo(startOf(LocalDate.parse(finding.get("measuredOn").asString())));
        }
    }

    @Test
    void duMuoiCa() {
        assertThat(cases()).hasSize(10);
    }

    /** 90 ngày còn hạn, 91 ngày thì không: số ước lượng mới hơn được dùng. */
    @ParameterizedTest
    @CsvSource({"90, 0, false", "91, 1, true"})
    void hanChinMuoiNgay(int daysAgo, int findings, boolean suggestMeasure) {
        BodyAssessmentResult result = assess(Gender.FEMALE,
                at(daysAgo, "61", "155").withBodyFat(new BigDecimal("30"), BodyFatMethod.INBODY),
                at(1, "61", "155").withBodyFat(new BigDecimal("35"), BodyFatMethod.VISUAL_ESTIMATE));

        assertThat(result.findings()).hasSize(findings);
        assertThat(result.suggestMeasure()).isEqualTo(suggestMeasure);
    }

    /** Hạn tính theo ngày Việt Nam: 00:30 sáng ở đây còn là hôm trước theo UTC. */
    @Test
    void hanTinhTheoNgayVietNam() {
        Instant justAfterMidnight = TODAY.minusDays(90).atTime(0, 30).atZone(ZONE).toInstant();

        assertThat(assess(Gender.MALE, BodyMeasurement.of(justAfterMidnight, new BigDecimal("70"), new BigDecimal("175")))
                .suggestMeasure()).isFalse();
    }

    @Test
    void thietBiKhacConHanThangSoUocLuongMoiHon() {
        BodyAssessmentResult result = assess(Gender.MALE,
                at(30, "80", "172").withBodyFat(new BigDecimal("20"), BodyFatMethod.DEVICE),
                at(1, "80", "172").withBodyFat(new BigDecimal("29"), BodyFatMethod.VISUAL_ESTIMATE));

        assertThat(result.findings()).isEmpty();
        assertThat(result.maxImpactLevel()).isEqualTo(ImpactLevel.HIGH);
    }

    @Test
    void haiLanDoCungNgayLayLanSau() {
        Instant morning = TODAY.atTime(7, 0).atZone(ZONE).toInstant();
        Instant evening = TODAY.atTime(19, 0).atZone(ZONE).toInstant();
        BodyMeasurement wrong = BodyMeasurement.of(morning, new BigDecimal("100"), new BigDecimal("175"));
        BodyMeasurement right = BodyMeasurement.of(evening, new BigDecimal("70"), new BigDecimal("175"));

        assertThat(assess(Gender.MALE, right, wrong).bmi()).isEqualByComparingTo("22.9");
        assertThat(assess(Gender.MALE, wrong, right).bmi()).isEqualByComparingTo("22.9");
    }

    /** Cao 200 cm thì BMI = cân nặng ÷ 4. So bằng giá trị chưa làm tròn: 119,99 kg hiện 30,0 nhưng chưa tới ngưỡng. */
    @ParameterizedTest
    @CsvSource({"120, 30.0, LOW", "119.99, 30.0, HIGH", "119.79, 29.9, HIGH"})
    void nguongBmiCao(String weight, String shown, ImpactLevel impact) {
        BodyAssessmentResult result = assess(Gender.MALE, at(1, weight, "200"));

        assertThat(result.bmi()).isEqualByComparingTo(shown);
        assertThat(result.maxImpactLevel()).isEqualTo(impact);
    }

    /** Tái cấu trúc luôn được gợi ý; giảm mỡ chỉ khi BMI từ 25. */
    @ParameterizedTest
    @CsvSource({"100, MODERATE, 2", "99.99, HIGH, 1"})
    void nguongBmiVuaKhiMoCao(String weight, ImpactLevel impact, int goals) {
        BodyAssessmentResult result =
                assess(Gender.MALE, at(1, weight, "200").withBodyFat(new BigDecimal("25"), BodyFatMethod.INBODY));

        assertThat(result.maxImpactLevel()).isEqualTo(impact);
        assertThat(SuggestedGoals.of(result.maxImpactLevel(), result.findings())).hasSize(goals);
    }

    @ParameterizedTest
    @CsvSource({"MALE, 24.9, 0", "MALE, 25, 1", "FEMALE, 31.9, 0", "FEMALE, 32, 1"})
    void nguongMoTheoGioiTinh(Gender gender, String percent, int findings) {
        assertThat(assess(gender, at(1, "60", "170").withBodyFat(new BigDecimal(percent), BodyFatMethod.DEVICE))
                .findings()).hasSize(findings);
    }

    @ParameterizedTest
    @CsvSource({"9.9, 90, 0", "10, 90, 1", "9.9, 89.9, 1"})
    void nguongNoiTangVaKhoiCo(String visceral, String muscle, int findings) {
        assertThat(assess(Gender.MALE, new BodyMeasurement(
                        startOf(TODAY), new BigDecimal("65"), new BigDecimal("172"), null, null, null,
                        new BigDecimal(muscle), new BigDecimal(visceral), null))
                .findings()).hasSize(findings);
    }

    @Test
    void duBonPhatHienThiLayMucChatNhat() {
        BodyAssessmentResult result = assess(Gender.MALE, new BodyMeasurement(
                startOf(TODAY), new BigDecimal("110"), new BigDecimal("172"), new BigDecimal("38"),
                BodyFatMethod.INBODY, null, new BigDecimal("80"), new BigDecimal("15"), null));

        assertThat(result.findings()).extracting(BodyAssessmentFinding::type).containsExactly(FindingType.values());
        assertThat(result.maxImpactLevel()).isEqualTo(ImpactLevel.LOW);
        assertThat(SuggestedGoals.of(result.maxImpactLevel(), result.findings()))
                .containsExactly("ENDURANCE", "FAT_LOSS", "MUSCLE_GAIN", "RECOMPOSITION");
    }

    /** Chỉ số thiếu ở lần đo mới thì lấy từ lần gần nhất có chỉ số đó. */
    @Test
    void chiSoKhacLayTuLanGanNhatCoSo() {
        BodyAssessmentResult result = assess(Gender.MALE,
                new BodyMeasurement(startOf(TODAY.minusDays(20)), new BigDecimal("68"), new BigDecimal("172"), null,
                        null, null, null, new BigDecimal("12"), null),
                at(1, "67", "172"));

        assertThat(result.findings()).singleElement().satisfies(finding -> {
            assertThat(finding.type()).isEqualTo(FindingType.HIGH_VISCERAL_FAT);
            assertThat(finding.measuredAt()).isEqualTo(startOf(TODAY.minusDays(20)));
        });
    }

    @Test
    void lamTronTheoCotTruocKhiSoSanh() {
        BodyMeasurement measurement = new BodyMeasurement(
                Instant.parse("2026-12-26T02:03:59.999Z"), new BigDecimal("62.455"), new BigDecimal("165.04"),
                new BigDecimal("31.95"), BodyFatMethod.DEVICE, null, null, null, null);

        assertThat(measurement.measuredAt()).isEqualTo("2026-12-26T02:03:00Z");
        assertThat(measurement.weightKg()).isEqualTo(new BigDecimal("62.46"));
        assertThat(measurement.heightCm()).isEqualTo(new BigDecimal("165.0"));
        assertThat(assess(Gender.FEMALE, measurement).findings()).hasSize(1);
    }

    @Test
    void toStringKhongInSoLieu() {
        BodyMeasurement measurement = at(1, "87.65", "172").withBodyFat(new BigDecimal("39.1"), BodyFatMethod.INBODY);
        BodyAssessmentResult result = assess(Gender.MALE, measurement);

        assertThat(measurement + " " + result + " " + result.findings())
                .doesNotContain("87.65").doesNotContain("172").doesNotContain("39.1").doesNotContain("29.6");
    }

    private static BodyAssessmentResult assess(Gender gender, BodyMeasurement... measurements) {
        return new BodyAssessmentService(gender, THRESHOLDS, TODAY, ZONE).assess(List.of(measurements));
    }

    private static BodyMeasurement at(int daysAgo, String weight, String height) {
        return BodyMeasurement.of(startOf(TODAY.minusDays(daysAgo)), new BigDecimal(weight), new BigDecimal(height));
    }

    private static Instant startOf(LocalDate date) {
        return date.atStartOfDay(ZONE).toInstant();
    }

    private static Stream<Arguments> cases() {
        List<Arguments> cases = new ArrayList<>();
        FILE.get("assess").forEach(sample -> cases.add(
                Arguments.of(sample.get("ten").asString(), sample.get("dauVao"), sample.get("ketQua"))));
        return cases.stream();
    }

    private static AssessmentThresholds thresholds() {
        JsonNode config = FILE.get("config").get(0);
        return new AssessmentThresholds(
                decimal(config, "bmiModerate"), decimal(config, "bmiHigh"), decimal(config, "fatHighMale"),
                decimal(config, "fatHighFemale"), decimal(config, "visceralHigh"), decimal(config, "smmLow"),
                config.get("validDays").asInt());
    }

    private static BigDecimal decimal(JsonNode node, String field) {
        return node.has(field) ? new BigDecimal(node.get(field).asString()) : null;
    }

    private static JsonNode read() {
        return JsonMapper.shared().readTree(Path.of("src/test/resources/ca-kiem-thu/04-danh-gia-the-trang.json").toFile());
    }
}

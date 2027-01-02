package com.gym.body.domain;

import com.gym.body.BodyFatMethod;
import com.gym.body.BodyMeasurement;
import com.gym.body.FindingBasis;
import com.gym.body.FindingType;
import com.gym.exercise.ImpactLevel;
import com.gym.identity.Gender;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** Đánh giá thể trạng (05 mục 6; BR-27, 28, 33). Java thuần. */
public final class BodyAssessmentService {

    private static final Comparator<BodyMeasurement> BY_TIME = Comparator.comparing(BodyMeasurement::measuredAt);

    private final Gender gender;
    private final AssessmentThresholds thresholds;
    private final LocalDate today;
    private final ZoneId zone;

    /** @param zone múi giờ để đổi thời điểm đo ra ngày */
    public BodyAssessmentService(Gender gender, AssessmentThresholds thresholds, LocalDate today, ZoneId zone) {
        this.gender = gender;
        this.thresholds = thresholds;
        this.today = today;
        this.zone = zone;
    }

    /** @param measurements ít nhất một lần đo, thứ tự bất kỳ */
    public BodyAssessmentResult assess(List<BodyMeasurement> measurements) {
        BodyMeasurement base = measurements.stream().max(BY_TIME).orElseThrow();
        List<BodyMeasurement> used = new ArrayList<>(List.of(base));
        List<BodyAssessmentFinding> findings = new ArrayList<>();
        ImpactLevel impact = ImpactLevel.HIGH;

        if (base.bmiAtLeast(thresholds.bmiHigh())) {
            findings.add(finding(FindingType.HIGH_BMI, base.bmi(), thresholds.bmiHigh(), base));
            impact = impact.stricter(ImpactLevel.LOW);
        }

        Optional<BodyMeasurement> fat = pickBodyFat(measurements);
        if (fat.isPresent()) {
            BodyMeasurement source = fat.get();
            used.add(source);
            BigDecimal limit = thresholds.fatHigh(gender);
            if (source.bodyFatPercent().compareTo(limit) >= 0) {
                findings.add(finding(FindingType.HIGH_BODY_FAT, source.bodyFatPercent(), limit, source));
                if (base.bmiAtLeast(thresholds.bmiModerate())) {
                    impact = impact.stricter(ImpactLevel.MODERATE);
                }
            }
        }

        Optional<BodyMeasurement> visceral = latestWith(measurements, BodyMeasurement::visceralFatLevel);
        if (visceral.isPresent()) {
            BodyMeasurement source = visceral.get();
            used.add(source);
            if (source.visceralFatLevel().compareTo(thresholds.visceralHigh()) >= 0) {
                findings.add(finding(FindingType.HIGH_VISCERAL_FAT, source.visceralFatLevel(),
                        thresholds.visceralHigh(), source));
            }
        }

        Optional<BodyMeasurement> muscle =
                latestWith(measurements, BodyMeasurement::skeletalMusclePercentOfStandard);
        if (muscle.isPresent()) {
            BodyMeasurement source = muscle.get();
            used.add(source);
            if (source.skeletalMusclePercentOfStandard().compareTo(thresholds.muscleLowPercent()) < 0) {
                findings.add(finding(FindingType.LOW_MUSCLE_MASS, source.skeletalMusclePercentOfStandard(),
                        thresholds.muscleLowPercent(), source));
            }
        }

        boolean suggestMeasure = used.stream().anyMatch(measurement -> !isValid(measurement))
                || findings.stream().anyMatch(finding -> finding.basis() == FindingBasis.ESTIMATED);
        return new BodyAssessmentResult(base.bmi(), impact, List.copyOf(findings), suggestMeasure);
    }

    /** BR-33: InBody còn hạn → thiết bị khác còn hạn → số mới nhất bất kỳ. */
    private Optional<BodyMeasurement> pickBodyFat(List<BodyMeasurement> measurements) {
        for (BodyFatMethod method : List.of(BodyFatMethod.INBODY, BodyFatMethod.DEVICE)) {
            Optional<BodyMeasurement> valid = measurements.stream()
                    .filter(measurement -> measurement.bodyFatMethod() == method && isValid(measurement))
                    .max(BY_TIME);
            if (valid.isPresent()) {
                return valid;
            }
        }
        return latestWith(measurements, BodyMeasurement::bodyFatPercent);
    }

    private boolean isValid(BodyMeasurement measurement) {
        LocalDate measuredOn = measurement.measuredAt().atZone(zone).toLocalDate();
        return ChronoUnit.DAYS.between(measuredOn, today) <= thresholds.validDays();
    }

    private static Optional<BodyMeasurement> latestWith(
            List<BodyMeasurement> measurements, Function<BodyMeasurement, BigDecimal> value) {
        return measurements.stream().filter(measurement -> value.apply(measurement) != null).max(BY_TIME);
    }

    private static BodyAssessmentFinding finding(
            FindingType type, BigDecimal value, BigDecimal threshold, BodyMeasurement source) {
        boolean estimated =
                type == FindingType.HIGH_BODY_FAT && source.bodyFatMethod() == BodyFatMethod.VISUAL_ESTIMATE;
        return new BodyAssessmentFinding(
                type,
                value.setScale(1, RoundingMode.HALF_UP),
                threshold,
                estimated ? FindingBasis.ESTIMATED : FindingBasis.MEASURED,
                source.measuredAt());
    }
}

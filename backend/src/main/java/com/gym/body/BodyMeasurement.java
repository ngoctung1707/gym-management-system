package com.gym.body;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Số liệu của một lần đo, đã làm tròn đúng như cột trong CSDL: số đem so với ngưỡng luôn là số được lưu.
 *
 * @param bodyFatPercent {@code null} cùng lúc với {@code bodyFatMethod}
 */
public record BodyMeasurement(
        Instant measuredAt,
        BigDecimal weightKg,
        BigDecimal heightCm,
        BigDecimal bodyFatPercent,
        BodyFatMethod bodyFatMethod,
        BigDecimal skeletalMuscleMassKg,
        BigDecimal skeletalMusclePercentOfStandard,
        BigDecimal visceralFatLevel,
        Integer bmrKcal) {

    private static final BigDecimal CM2_PER_M2 = BigDecimal.valueOf(10_000);

    public BodyMeasurement {
        measuredAt = measuredAt.truncatedTo(ChronoUnit.MINUTES);
        weightKg = round(weightKg, 2);
        heightCm = round(heightCm, 1);
        bodyFatPercent = round(bodyFatPercent, 1);
        skeletalMuscleMassKg = round(skeletalMuscleMassKg, 2);
        skeletalMusclePercentOfStandard = round(skeletalMusclePercentOfStandard, 1);
        visceralFatLevel = round(visceralFatLevel, 1);
    }

    /** Chỉ có hai số bắt buộc. */
    public static BodyMeasurement of(Instant measuredAt, BigDecimal weightKg, BigDecimal heightCm) {
        return new BodyMeasurement(measuredAt, weightKg, heightCm, null, null, null, null, null, null);
    }

    public BodyMeasurement withBodyFat(BigDecimal percent, BodyFatMethod method) {
        return new BodyMeasurement(measuredAt, weightKg, heightCm, percent, method, skeletalMuscleMassKg,
                skeletalMusclePercentOfStandard, visceralFatLevel, bmrKcal);
    }

    /** Chỉ để hiển thị, một chữ số lẻ. So với ngưỡng thì dùng {@link #bmiAtLeast}. */
    public BigDecimal bmi() {
        return weightKg.multiply(CM2_PER_M2).divide(heightCm.pow(2), 1, RoundingMode.HALF_UP);
    }

    /** So bằng phép nhân nên không có sai số: 29,97 hiện là 30,0 nhưng chưa tới ngưỡng 30. */
    public boolean bmiAtLeast(BigDecimal threshold) {
        return weightKg.multiply(CM2_PER_M2).compareTo(threshold.multiply(heightCm.pow(2))) >= 0;
    }

    /** Không in số liệu: đây là dữ liệu sức khỏe, không được vào log. */
    @Override
    public String toString() {
        return "BodyMeasurement[measuredAt=" + measuredAt + "]";
    }

    private static BigDecimal round(BigDecimal value, int scale) {
        return value == null ? null : value.setScale(scale, RoundingMode.HALF_UP);
    }
}

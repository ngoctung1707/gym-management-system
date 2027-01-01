package com.gym.body.api;

import com.gym.body.BodyFatMethod;
import com.gym.body.BodyMeasurement;
import com.gym.body.application.BodyMetricView;
import com.gym.body.application.PlainNumber;
import com.gym.body.domain.MetricSource;
import java.math.BigDecimal;
import java.time.Instant;

record BodyMetricResponse(
        long id,
        MetricSource source,
        Instant measuredAt,
        BigDecimal weightKg,
        BigDecimal heightCm,
        BigDecimal bmi,
        BigDecimal bodyFatPercent,
        BodyFatMethod bodyFatMethod,
        BigDecimal skeletalMuscleMassKg,
        BigDecimal skeletalMusclePercentOfStandard,
        BigDecimal visceralFatLevel,
        Integer bmrKcal) {

    static BodyMetricResponse of(BodyMetricView view) {
        BodyMeasurement measurement = view.measurement();
        return new BodyMetricResponse(
                view.id(),
                view.source(),
                measurement.measuredAt(),
                PlainNumber.of(measurement.weightKg()),
                PlainNumber.of(measurement.heightCm()),
                PlainNumber.of(measurement.bmi()),
                PlainNumber.of(measurement.bodyFatPercent()),
                measurement.bodyFatMethod(),
                PlainNumber.of(measurement.skeletalMuscleMassKg()),
                PlainNumber.of(measurement.skeletalMusclePercentOfStandard()),
                PlainNumber.of(measurement.visceralFatLevel()),
                measurement.bmrKcal());
    }

    /** Không in số liệu sức khỏe. */
    @Override
    public String toString() {
        return "BodyMetricResponse[id=" + id + "]";
    }
}

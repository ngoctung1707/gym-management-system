package com.gym.body.domain;

import com.gym.body.BodyFatMethod;
import com.gym.body.BodyMeasurement;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Một lần đo, không sửa sau khi lưu. Chưa ánh xạ {@code import_batch_id} (T2-04) và {@code body_fat_reference_id}
 * (T3-04).
 */
@Entity
public class BodyMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long memberId;

    @Enumerated(EnumType.STRING)
    private MetricSource source;

    private Instant measuredAt;
    private BigDecimal weightKg;
    private BigDecimal heightCm;
    private BigDecimal bodyFatPercent;

    @Enumerated(EnumType.STRING)
    private BodyFatMethod bodyFatMethod;

    private BigDecimal skeletalMuscleMassKg;
    private BigDecimal skeletalMusclePercentOfStandard;
    private BigDecimal visceralFatLevel;
    private Integer bmrKcal;
    private Instant createdAt;

    protected BodyMetric() {
    }

    public BodyMetric(long memberId, MetricSource source, BodyMeasurement measurement, Instant now) {
        this.memberId = memberId;
        this.source = source;
        this.measuredAt = measurement.measuredAt();
        this.weightKg = measurement.weightKg();
        this.heightCm = measurement.heightCm();
        this.bodyFatPercent = measurement.bodyFatPercent();
        this.bodyFatMethod = measurement.bodyFatMethod();
        this.skeletalMuscleMassKg = measurement.skeletalMuscleMassKg();
        this.skeletalMusclePercentOfStandard = measurement.skeletalMusclePercentOfStandard();
        this.visceralFatLevel = measurement.visceralFatLevel();
        this.bmrKcal = measurement.bmrKcal();
        this.createdAt = now;
    }

    public Long id() {
        return id;
    }

    public MetricSource source() {
        return source;
    }

    public Instant measuredAt() {
        return measuredAt;
    }

    public BodyMeasurement measurement() {
        return new BodyMeasurement(measuredAt, weightKg, heightCm, bodyFatPercent, bodyFatMethod, skeletalMuscleMassKg,
                skeletalMusclePercentOfStandard, visceralFatLevel, bmrKcal);
    }
}

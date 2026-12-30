package com.gym.body.domain;

import com.gym.identity.Gender;
import java.math.BigDecimal;

/** Ngưỡng đánh giá, lấy từ tham số hệ thống {@code body.*}. */
public record AssessmentThresholds(
        BigDecimal bmiModerate,
        BigDecimal bmiHigh,
        BigDecimal fatHighMale,
        BigDecimal fatHighFemale,
        BigDecimal visceralHigh,
        BigDecimal muscleLowPercent,
        int validDays) {

    BigDecimal fatHigh(Gender gender) {
        return gender == Gender.MALE ? fatHighMale : fatHighFemale;
    }
}

package com.gym.body.api;

import com.gym.body.BodyFatMethod;
import com.gym.body.BodyMeasurement;
import com.gym.config.BusinessException;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/** Giới hạn khớp cột trong CSDL: vượt ra ngoài thì thành lỗi 500. */
record BodyMetricRequest(
        Instant measuredAt,
        @NotNull(message = "Bắt buộc")
        @DecimalMin(value = "20", message = "Từ 20 đến 400 kg")
        @DecimalMax(value = "400", message = "Từ 20 đến 400 kg")
        BigDecimal weightKg,
        @NotNull(message = "Bắt buộc")
        @DecimalMin(value = "100", message = "Từ 100 đến 250 cm")
        @DecimalMax(value = "250", message = "Từ 100 đến 250 cm")
        BigDecimal heightCm,
        @DecimalMin(value = "1", message = "Từ 1 đến 75 %")
        @DecimalMax(value = "75", message = "Từ 1 đến 75 %")
        BigDecimal bodyFatPercent,
        BodyFatMethod bodyFatMethod,
        Long bodyFatReferenceId,
        @DecimalMin(value = "0.01", message = "Từ 0,01 đến 999,99 kg")
        @DecimalMax(value = "999.99", message = "Từ 0,01 đến 999,99 kg")
        BigDecimal skeletalMuscleMassKg,
        @DecimalMin(value = "0.1", message = "Từ 0,1 đến 9999,9 %")
        @DecimalMax(value = "9999.9", message = "Từ 0,1 đến 9999,9 %")
        BigDecimal skeletalMusclePercentOfStandard,
        // Giới hạn dưới là 0 nên phải chặn cả số có số mũ âm rất lớn: làm tròn số đó tốn hết bộ nhớ.
        @Digits(integer = 1000, fraction = 20, message = "Từ 0 đến 999,9")
        @DecimalMin(value = "0", message = "Từ 0 đến 999,9")
        @DecimalMax(value = "999.9", message = "Từ 0 đến 999,9")
        BigDecimal visceralFatLevel,
        @Min(value = 500, message = "Từ 500 đến 5000 kcal")
        @Max(value = 5000, message = "Từ 500 đến 5000 kcal")
        Integer bmrKcal) {

    private static final Instant EARLIEST = Instant.parse("1999-12-31T17:00:00Z");

    /** @param now dùng khi không gửi thời điểm đo */
    BodyMeasurement toMeasurement(Instant now) {
        if (measuredAt != null && measuredAt.isBefore(EARLIEST)) {
            throw BusinessException.invalidField("measuredAt", "Từ năm 2000 trở đi");
        }
        if (bodyFatPercent != null && bodyFatMethod == null) {
            throw BusinessException.invalidField("bodyFatMethod", "Hãy chọn cách đo % mỡ");
        }
        if (bodyFatPercent == null && bodyFatMethod != null) {
            throw BusinessException.invalidField("bodyFatPercent", "Hãy nhập % mỡ");
        }
        // Chưa có hình tham chiếu nào, T3-04 bổ sung.
        if (bodyFatReferenceId != null) {
            throw BusinessException.invalidField("bodyFatReferenceId", "Hình tham chiếu không tồn tại");
        }
        return new BodyMeasurement(
                measuredAt == null ? now : measuredAt,
                weightKg,
                heightCm,
                bodyFatPercent,
                bodyFatMethod,
                skeletalMuscleMassKg,
                skeletalMusclePercentOfStandard,
                visceralFatLevel,
                bmrKcal);
    }

    /** Không in số liệu: đây là dữ liệu sức khỏe, không được vào log. */
    @Override
    public String toString() {
        return "BodyMetricRequest[]";
    }
}

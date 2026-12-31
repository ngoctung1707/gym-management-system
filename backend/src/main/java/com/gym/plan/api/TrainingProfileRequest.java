package com.gym.plan.api;

import com.gym.config.BusinessException;
import com.gym.exercise.BodyRegion;
import com.gym.exercise.Level;
import com.gym.plan.domain.TrainingPreferences;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.text.Normalizer;
import java.util.List;
import java.util.Set;
import org.hibernate.validator.constraints.Range;

record TrainingProfileRequest(
        @NotNull(message = "Bắt buộc") Long goalId,
        @NotNull(message = "Bắt buộc") Level level,
        @NotEmpty(message = "Chọn ít nhất một ngày")
        @Size(max = 7, message = "Tối đa 7 ngày")
        List<@NotNull(message = "Bắt buộc") @Range(min = 1, max = 7, message = "Từ 1 đến 7") Integer> availableDays,
        @NotNull(message = "Bắt buộc")
        @Range(min = 30, max = 180, message = "Từ 30 đến 180 phút")
        Integer maxSessionMinutes,
        @NotNull(message = "Bắt buộc") List<@NotNull(message = "Bắt buộc") BodyRegion> injuredRegions,
        @NotNull(message = "Bắt buộc") List<@NotNull(message = "Bắt buộc") Long> focusMuscleGroupIds,
        @Size(max = 500, message = "Tối đa 500 ký tự")
        @Pattern(regexp = "[\\P{Cntrl}\\n]*", message = "Có ký tự không hợp lệ")
        String note) {

    TrainingProfileRequest {
        note = note == null || note.isBlank()
                ? null
                : Normalizer.normalize(note, Normalizer.Form.NFC).strip().replace("\r\n", "\n").replace('\t', ' ');
    }

    TrainingPreferences toPreferences() {
        if (Set.copyOf(availableDays).size() != availableDays.size()) {
            throw BusinessException.invalidField("availableDays", "Có ngày bị lặp lại");
        }
        return new TrainingPreferences(goalId, level, Set.copyOf(availableDays), maxSessionMinutes,
                Set.copyOf(injuredRegions), Set.copyOf(focusMuscleGroupIds), note);
    }

    /** Không in chấn thương và ghi chú: đây là dữ liệu sức khỏe, không được vào log. */
    @Override
    public String toString() {
        return "TrainingProfileRequest[]";
    }
}

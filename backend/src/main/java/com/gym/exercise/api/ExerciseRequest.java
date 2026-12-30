package com.gym.exercise.api;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.exercise.MeasurementType;
import com.gym.exercise.Mechanic;
import com.gym.exercise.domain.ExerciseContent;
import com.gym.exercise.domain.VideoSource;
import com.gym.exercise.domain.YoutubeLink;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.text.Normalizer;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/** Chữ được chuẩn hóa trước khi kiểm tra; ảnh và video để trống coi như không có. */
record ExerciseRequest(
        @NotBlank(message = "Bắt buộc")
        @Size(max = 160, message = "Tối đa 160 ký tự")
        @Pattern(regexp = "\\P{Cntrl}*", message = "Có ký tự không hợp lệ")
        String name,

        @NotBlank(message = "Bắt buộc")
        @Size(max = 160, message = "Tối đa 160 ký tự")
        @Pattern(regexp = "\\P{Cntrl}*", message = "Có ký tự không hợp lệ")
        String nameVi,

        @NotBlank(message = "Bắt buộc")
        @Size(max = 5_000, message = "Tối đa 5.000 ký tự")
        @Pattern(regexp = "[\\P{Cntrl}\\n]*", message = "Có ký tự không hợp lệ")
        String instructions,

        @NotNull(message = "Bắt buộc") ExerciseCategory category,
        Mechanic mechanic,
        @NotNull(message = "Bắt buộc") Level difficulty,
        @NotNull(message = "Bắt buộc") ImpactLevel impactLevel,
        @NotNull(message = "Bắt buộc") MeasurementType measurementType,
        @NotNull(message = "Bắt buộc") Boolean perSide,
        @NotEmpty(message = "Chọn ít nhất một nhóm cơ chính") List<@NotNull(message = "Bắt buộc") Long> primaryMuscleIds,
        @NotNull(message = "Bắt buộc") List<@NotNull(message = "Bắt buộc") Long> secondaryMuscleIds,
        @NotNull(message = "Bắt buộc") List<@NotNull(message = "Bắt buộc") BodyRegion> contraindications,
        @NotNull(message = "Bắt buộc") List<@NotNull(message = "Bắt buộc") Long> equipmentIds,
        String imagePath,
        VideoSource videoSource,
        String videoUrl,
        @NotNull(message = "Bắt buộc") Boolean submit,
        @NotNull(message = "Bắt buộc") Boolean confirmDuplicateName,
        Instant submittedAt) {

    ExerciseRequest {
        name = line(name);
        nameVi = line(nameVi);
        instructions = instructions == null
                ? null
                : Normalizer.normalize(instructions, Normalizer.Form.NFC).strip()
                        .replace("\r\n", "\n").replace('\t', ' ');
        imagePath = blankToNull(imagePath);
        videoUrl = blankToNull(videoUrl);
    }

    /** Bàn phím có thể gửi dấu tách rời chữ; gộp lại để tìm kiếm và so tên trùng cho kết quả đúng. */
    private static String line(String text) {
        return text == null
                ? null
                : Normalizer.normalize(text, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    /** @throws BusinessException {@code VIDEO_INVALID} khi thiếu một nửa hoặc không phải liên kết YouTube */
    ExerciseContent toContent() {
        if ((videoSource == null) != (videoUrl == null)) {
            throw new BusinessException(ErrorCode.VIDEO_INVALID);
        }
        String video = videoSource == VideoSource.YOUTUBE
                ? YoutubeLink.normalize(videoUrl).orElseThrow(() -> new BusinessException(ErrorCode.VIDEO_INVALID))
                : videoUrl;
        return new ExerciseContent(
                name, nameVi, instructions, category, mechanic, difficulty, impactLevel, measurementType, perSide,
                Set.copyOf(primaryMuscleIds), Set.copyOf(secondaryMuscleIds), Set.copyOf(contraindications),
                Set.copyOf(equipmentIds), imagePath, videoSource, video);
    }
}

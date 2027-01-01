package com.gym.plan.api;

import com.gym.identity.AccountText;
import com.gym.plan.domain.EditedExercise;
import com.gym.plan.domain.EditedSession;
import com.gym.plan.domain.SelectedExercise;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.text.Normalizer;
import java.util.List;
import org.hibernate.validator.constraints.Range;

/** Schema {@code TrainerPlanSession}. */
record TrainerPlanSessionRequest(
        @NotNull(message = "Bắt buộc") Long templateId,
        @NotNull(message = "Bắt buộc") @Range(min = 1, max = 7, message = "Từ 1 đến 7") Integer dayOfWeek,
        @NotEmpty(message = "Buổi cần ít nhất một bài")
        @Size(max = 30, message = "Tối đa 30 bài")
        List<@NotNull(message = "Bắt buộc") @Valid Exercise> exercises) {

    static List<EditedSession> toEdited(List<TrainerPlanSessionRequest> sessions) {
        return sessions.stream()
                .map(session -> new EditedSession(session.templateId, session.dayOfWeek,
                        session.exercises.stream().map(Exercise::toEdited).toList()))
                .toList();
    }

    /** Schema {@code TrainerPlanExercise}. */
    record Exercise(
            @NotNull(message = "Bắt buộc") Long exerciseId,
            @NotNull(message = "Bắt buộc") @Range(min = 1, max = 10, message = "Từ 1 đến 10") Integer sets,
            @Range(min = 1, max = 100, message = "Từ 1 đến 100") Integer repMin,
            @Range(min = 1, max = 100, message = "Từ 1 đến 100") Integer repMax,
            @Range(min = 5, max = 7200, message = "Từ 5 đến 7200 giây") Integer durationSeconds,
            @NotNull(message = "Bắt buộc") @Range(min = 0, max = 600, message = "Từ 0 đến 600 giây")
            Integer restSeconds,
            @Size(max = 255, message = "Tối đa 255 ký tự")
            @Pattern(regexp = AccountText.NO_CONTROL, message = "Có ký tự không hợp lệ")
            String overrideReason) {

        Exercise {
            overrideReason = overrideReason == null || overrideReason.isBlank()
                    ? null : Normalizer.normalize(overrideReason, Normalizer.Form.NFC).strip();
        }

        EditedExercise toEdited() {
            return new EditedExercise(
                    new SelectedExercise(exerciseId, sets, repMin, repMax, durationSeconds, restSeconds),
                    overrideReason);
        }

        /** Không in lý do: có thể nhắc tới chấn thương. */
        @Override
        public String toString() {
            return "Exercise[exerciseId=" + exerciseId + "]";
        }
    }
}

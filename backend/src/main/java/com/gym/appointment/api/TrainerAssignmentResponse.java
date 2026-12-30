package com.gym.appointment.api;

import com.gym.appointment.application.AssignmentView;
import com.gym.appointment.domain.AssignmentStatus;
import java.time.LocalDate;

/** Schema {@code TrainerAssignment}. */
record TrainerAssignmentResponse(
        long id,
        long memberId,
        long trainerId,
        String trainerName,
        AssignmentStatus status,
        LocalDate startDate,
        LocalDate endDate) {

    static TrainerAssignmentResponse of(AssignmentView view) {
        return new TrainerAssignmentResponse(
                view.id(),
                view.memberId(),
                view.trainerId(),
                view.trainerName(),
                view.status(),
                view.startDate(),
                view.endDate());
    }
}

package com.gym.appointment.application;

import com.gym.appointment.domain.AssignmentStatus;
import com.gym.appointment.domain.TrainerAssignment;
import java.time.LocalDate;

public record AssignmentView(
        long id,
        long memberId,
        long trainerId,
        String trainerName,
        AssignmentStatus status,
        LocalDate startDate,
        LocalDate endDate) {

    static AssignmentView of(TrainerAssignment assignment, String trainerName) {
        return new AssignmentView(
                assignment.id(),
                assignment.memberId(),
                assignment.trainerId(),
                trainerName,
                assignment.status(),
                assignment.startDate(),
                assignment.endDate());
    }
}

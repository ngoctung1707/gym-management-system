package com.gym.appointment.application;

import com.gym.appointment.domain.TrainerAssignmentRepository;
import com.gym.appointment.domain.TrainerAssignmentRepository.TrainerLoad;
import com.gym.config.GymCalendar;
import com.gym.profile.TrainerAssignments;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class CurrentAssignments implements TrainerAssignments {

    private final TrainerAssignmentRepository assignments;
    private final GymCalendar calendar;

    CurrentAssignments(TrainerAssignmentRepository assignments, GymCalendar calendar) {
        this.assignments = assignments;
        this.calendar = calendar;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> currentTrainer(long memberId) {
        return assignments.findTrainerOn(memberId, calendar.today());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> membersOf(long trainerId) {
        return assignments.findMembersOn(trainerId, calendar.today());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Integer> memberCounts() {
        return assignments.countMembersByTrainer(calendar.today()).stream()
                .collect(Collectors.toMap(TrainerLoad::getTrainerId, load -> Math.toIntExact(load.getMembers())));
    }

    @Override
    @Transactional(readOnly = true)
    public int memberCount(long trainerId) {
        return assignments.countMembersOn(trainerId, calendar.today());
    }
}

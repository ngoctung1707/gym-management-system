package com.gym.appointment.application;

import com.gym.appointment.TrainingAvailability.Preference;
import com.gym.appointment.domain.TrainerSuggestions.Suggestion;
import com.gym.membership.TrainerMembership;
import com.gym.profile.MemberContact;
import java.util.List;

/** Một hội viên có gói kèm PT đang chờ phân công. */
public record PendingAssignmentView(
        MemberContact member, TrainerMembership membership, Preference preference, List<Suggestion> suggestions) {
}

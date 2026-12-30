package com.gym.appointment.api;

import com.gym.appointment.application.PendingAssignmentView;
import com.gym.appointment.domain.TrainerSuggestions.Suggestion;
import com.gym.profile.MemberContact;
import java.time.LocalDate;
import java.util.List;

/** Schema {@code PendingAssignment}. */
record PendingAssignmentResponse(
        MemberRef member,
        long membershipId,
        String packageName,
        LocalDate startDate,
        String goalName,
        List<Integer> availableDays,
        Long preferredTrainerId,
        List<TrainerSuggestion> suggestions) {

    static PendingAssignmentResponse of(PendingAssignmentView view) {
        return new PendingAssignmentResponse(
                MemberRef.of(view.member()),
                view.membership().membershipId(),
                view.membership().packageName(),
                view.membership().startDate(),
                view.preference().goalName(),
                view.preference().availableDays().stream().sorted().toList(),
                view.membership().preferredTrainerId(),
                view.suggestions().stream().map(TrainerSuggestion::of).toList());
    }

    /** @param avatarUrl luôn {@code null} tới khi có endpoint {@code getFile} (T1-07) */
    record MemberRef(long memberId, String memberCode, String fullName, String phone, String avatarUrl) {

        static MemberRef of(MemberContact member) {
            return new MemberRef(member.memberId(), member.memberCode(), member.fullName(), member.phone(), null);
        }
    }

    record TrainerSuggestion(
            long trainerId, String fullName, String specialties, int memberCount, int maxMembers, int matchingDays) {

        static TrainerSuggestion of(Suggestion suggestion) {
            var trainer = suggestion.candidate();
            return new TrainerSuggestion(
                    trainer.trainerId(),
                    trainer.fullName(),
                    trainer.specialties(),
                    trainer.memberCount(),
                    trainer.maxMembers(),
                    suggestion.matchingDays());
        }
    }
}

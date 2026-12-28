package com.gym.identity.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gym.identity.Gender;
import com.gym.identity.MemberSummary;
import com.gym.identity.TrainerSummary;
import com.gym.identity.application.Account;
import java.time.LocalDate;
import java.util.List;

/** Schema {@code Me}. {@code avatarUrl} có khi làm ảnh đại diện (T2-12). */
@JsonInclude(JsonInclude.Include.NON_NULL)
record MeResponse(
        long userId,
        String role,
        List<String> permissions,
        String fullName,
        String email,
        String phone,
        boolean mustChangePassword,
        Member member,
        Trainer trainer) {

    static MeResponse of(Account account) {
        return new MeResponse(
                account.userId(),
                account.role(),
                account.permissions(),
                account.fullName(),
                account.email(),
                account.phone(),
                account.mustChangePassword(),
                account.member() == null ? null : Member.of(account.member()),
                account.trainer() == null ? null : Trainer.of(account.trainer()));
    }

    /** Schema {@code MeMember}. */
    record Member(long memberId, String memberCode, Gender gender, LocalDate dateOfBirth, boolean hasTrainer) {

        static Member of(MemberSummary member) {
            return new Member(
                    member.memberId(), member.memberCode(), member.gender(), member.dateOfBirth(), member.hasTrainer());
        }
    }

    /** Schema {@code MeTrainer}. */
    record Trainer(long trainerId, String specialties, String bio) {

        static Trainer of(TrainerSummary trainer) {
            return new Trainer(trainer.trainerId(), trainer.specialties(), trainer.bio());
        }
    }
}

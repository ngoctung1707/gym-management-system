package com.gym.report.api;

import com.gym.membership.MembershipStatus;
import com.gym.report.domain.MemberDirectory.Entry;
import java.time.LocalDate;

/** Schema {@code MemberRow}. */
record MemberRowResponse(
        MemberRef member,
        String userStatus,
        MembershipStatus membershipStatus,
        String packageName,
        LocalDate membershipEndDate,
        LocalDate lastCheckInDate,
        Long trainerId,
        String trainerName) {

    static MemberRowResponse of(Entry entry) {
        return new MemberRowResponse(
                new MemberRef(entry.memberId(), entry.memberCode(), entry.fullName(), entry.phone(), null),
                entry.userStatus(),
                entry.membershipStatus(),
                entry.packageName(),
                entry.membershipEndDate(),
                entry.lastCheckInDate(),
                entry.trainerId(),
                entry.trainerName());
    }

    /** @param avatarUrl luôn {@code null} tới khi có endpoint {@code getFile} (T1-07) */
    record MemberRef(long memberId, String memberCode, String fullName, String phone, String avatarUrl) {
    }
}

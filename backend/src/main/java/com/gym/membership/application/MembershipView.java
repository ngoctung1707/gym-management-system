package com.gym.membership.application;

import com.gym.membership.domain.Membership;
import com.gym.membership.domain.MembershipStatus;
import java.time.Instant;
import java.time.LocalDate;

public record MembershipView(
        long id,
        PackageView membershipPackage,
        MembershipStatus status,
        long price,
        LocalDate startDate,
        LocalDate endDate,
        Instant paymentDeadline,
        Long previousId,
        String cancelReason,
        Instant createdAt) {

    /** Gọi trong transaction: nội dung gói được nạp khi cần. */
    static MembershipView of(Membership membership) {
        return new MembershipView(
                membership.id(),
                PackageView.of(membership.membershipPackage()),
                membership.status(),
                membership.price(),
                membership.startDate(),
                membership.endDate(),
                membership.paymentDeadline(),
                membership.previousId(),
                membership.cancelReason(),
                membership.createdAt());
    }
}

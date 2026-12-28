package com.gym.membership;

import java.time.Instant;
import java.time.LocalDate;

/** Một gói của hội viên, cho module khác đọc. */
public record MembershipInfo(
        long id,
        long memberId,
        PackageInfo membershipPackage,
        MembershipStatus status,
        long price,
        LocalDate startDate,
        LocalDate endDate,
        Instant paymentDeadline,
        Long previousId,
        String cancelReason,
        Instant createdAt) {

    public record PackageInfo(
            long id,
            String name,
            String description,
            int durationDays,
            long price,
            int ptSessionCount,
            int maxFreezeDays) {
    }
}

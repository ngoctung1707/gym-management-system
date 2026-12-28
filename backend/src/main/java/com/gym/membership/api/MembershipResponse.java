package com.gym.membership.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gym.membership.application.MembershipView;
import com.gym.membership.domain.MembershipStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Schema {@code Membership}. */
record MembershipResponse(
        long id,
        @JsonProperty("package") MembershipPackageResponse membershipPackage,
        MembershipStatus status,
        long price,
        LocalDate startDate,
        LocalDate endDate,
        OffsetDateTime paymentDeadline,
        Long previousMembershipId,
        String cancelReason,
        OffsetDateTime createdAt) {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    /** {@code null} khi không có gói. */
    static MembershipResponse of(MembershipView view) {
        return view == null ? null : new MembershipResponse(
                view.id(),
                MembershipPackageResponse.of(view.membershipPackage()),
                view.status(),
                view.price(),
                view.startDate(),
                view.endDate(),
                local(view.paymentDeadline()),
                view.previousId(),
                view.cancelReason(),
                local(view.createdAt()));
    }

    private static OffsetDateTime local(Instant instant) {
        return instant == null ? null : instant.atZone(VIETNAM).toOffsetDateTime();
    }
}

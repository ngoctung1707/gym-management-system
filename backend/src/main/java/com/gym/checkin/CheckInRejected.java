package com.gym.checkin;

import com.gym.profile.MemberContact;
import java.time.Instant;

/** @param member {@code null} khi không biết là ai */
public record CheckInRejected(
        MemberContact member, CheckInMethod method, RejectionReason reason, Instant occurredAt, String kioskName) {
}

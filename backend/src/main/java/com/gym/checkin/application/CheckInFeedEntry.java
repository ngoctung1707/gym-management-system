package com.gym.checkin.application;

import com.gym.checkin.CheckInMethod;
import com.gym.checkin.RejectionReason;
import com.gym.profile.MemberContact;
import java.time.Instant;

/**
 * Một dòng nhật ký.
 *
 * @param member {@code null} khi không biết là ai
 * @param reason {@code null} là được vào
 */
public record CheckInFeedEntry(
        Instant occurredAt,
        CheckInMethod method,
        MemberContact member,
        RejectionReason reason,
        String note,
        String kioskName) {
}

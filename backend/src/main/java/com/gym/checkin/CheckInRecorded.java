package com.gym.checkin;

import com.gym.profile.MemberContact;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Một lượt check-in mới. Quét lại trong khoảng chống lặp không phát sự kiện này.
 *
 * @param kioskName {@code null} khi check-in thủ công
 * @param note lý do của lượt thủ công, {@code null} với cách khác
 */
public record CheckInRecorded(
        long checkInId,
        MemberContact member,
        CheckInMethod method,
        Instant checkedInAt,
        LocalDate businessDate,
        String kioskName,
        String note) {
}

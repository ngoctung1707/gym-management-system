package com.gym.checkin.application;

import com.gym.checkin.TodaySessionProvider.TodaySession;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Lượt vào được, để Kiosk hiện cho hội viên.
 *
 * @param checkedInAt lúc check-in; khi {@code alreadyCheckedIn} thì là lượt trước
 * @param daysLeft số ngày từ hôm nay tới ngày cuối của gói; ngày cuối là 0
 * @param todaySession {@code null} khi hôm nay không có buổi tập
 */
public record KioskCheckIn(
        boolean alreadyCheckedIn,
        Instant checkedInAt,
        String memberName,
        String packageName,
        LocalDate membershipEndDate,
        int daysLeft,
        TodaySession todaySession) {
}

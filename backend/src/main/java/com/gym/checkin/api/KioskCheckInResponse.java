package com.gym.checkin.api;

import com.gym.checkin.TodaySessionProvider.TodaySession;
import com.gym.checkin.application.KioskCheckIn;
import java.time.Instant;
import java.time.LocalDate;

/** Schema {@code KioskCheckInResult}. */
record KioskCheckInResponse(
        boolean alreadyCheckedIn,
        Instant checkedInAt,
        String memberName,
        String packageName,
        LocalDate membershipEndDate,
        int daysLeft,
        TodaySession todaySession) {

    static KioskCheckInResponse of(KioskCheckIn checkIn) {
        return new KioskCheckInResponse(
                checkIn.alreadyCheckedIn(),
                checkIn.checkedInAt(),
                checkIn.memberName(),
                checkIn.packageName(),
                checkIn.membershipEndDate(),
                checkIn.daysLeft(),
                checkIn.todaySession());
    }
}

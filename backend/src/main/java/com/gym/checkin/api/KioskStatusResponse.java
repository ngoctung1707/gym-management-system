package com.gym.checkin.api;

import com.gym.checkin.application.KioskState;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

/** Schema {@code KioskStatus}. */
record KioskStatusResponse(
        String gymName,
        String openTime,
        String closeTime,
        boolean isOpenToday,
        boolean faceServiceUp,
        int maxFaceAttempts,
        Instant serverTime) {

    private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    static KioskStatusResponse of(KioskState state) {
        return new KioskStatusResponse(
                state.gymName(),
                HOUR_MINUTE.format(state.openTime()),
                HOUR_MINUTE.format(state.closeTime()),
                state.openToday(),
                state.faceServiceUp(),
                state.maxFaceAttempts(),
                state.serverTime());
    }
}

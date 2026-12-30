package com.gym.checkin.application;

import java.time.Instant;
import java.time.LocalTime;

public record KioskState(
        String gymName,
        LocalTime openTime,
        LocalTime closeTime,
        boolean openToday,
        boolean faceServiceUp,
        int maxFaceAttempts,
        Instant serverTime) {
}

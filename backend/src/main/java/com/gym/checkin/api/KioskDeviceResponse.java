package com.gym.checkin.api;

import com.gym.checkin.application.KioskDeviceView;
import java.time.Instant;

/** Schema {@code KioskDevice}. */
record KioskDeviceResponse(long id, String name, boolean isActive, Instant lastSeenAt) {

    static KioskDeviceResponse of(KioskDeviceView device) {
        return new KioskDeviceResponse(device.id(), device.name(), device.active(), device.lastSeenAt());
    }
}

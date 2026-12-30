package com.gym.checkin.application;

import com.gym.checkin.domain.KioskDevice;
import java.time.Instant;

/** @param lastSeenAt sai lệch tối đa một phút; {@code null} khi thiết bị chưa gọi lần nào */
public record KioskDeviceView(long id, String name, boolean active, Instant lastSeenAt) {

    static KioskDeviceView of(KioskDevice device) {
        return new KioskDeviceView(device.id(), device.name(), device.isActive(), device.lastSeenAt());
    }
}

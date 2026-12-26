package com.gym.identity;

/** Thiết bị Kiosk đang gọi API. Không gắn với tài khoản nào, chỉ có quyền {@code kiosk:checkin}. */
public record KioskPrincipal(long deviceId) {
}

package com.gym.identity;

import java.util.Optional;

/** Do module {@code checkin} cài đặt: {@code identity} giữ quy tắc bảo mật nhưng không được phụ thuộc {@code checkin}. */
public interface KioskKeyVerifier {

    /** Trống nếu khóa sai hoặc thiết bị đã bị vô hiệu hóa. */
    Optional<KioskPrincipal> verify(String apiKey);
}

package com.gym.checkin;

import java.time.LocalDate;
import java.util.Optional;

/** Do module {@code plan} cài đặt: {@code checkin} hiện buổi tập hôm nay nhưng không được phụ thuộc {@code plan}. */
public interface TodaySessionProvider {

    /** Gọi sau khi lượt check-in đã lưu, ngoài transaction. */
    Optional<TodaySession> todaySession(long memberId, LocalDate date);

    /** @param sessionType giá trị của {@code SessionType} trong 04-api.yaml */
    record TodaySession(String name, int estimatedMinutes, String sessionType) {
    }
}

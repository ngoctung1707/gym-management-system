package com.gym.config;

import java.time.LocalDate;
import java.util.Set;

/** Lịch mở cửa của phòng gym. Phòng gym mở mọi ngày trừ ngày nghỉ lễ đã khai báo. */
public interface GymCalendar {

    /** Ngày hiện tại theo giờ Việt Nam, lấy từ {@code Clock}. */
    LocalDate today();

    boolean isClosed(LocalDate date);

    /** Các ngày nghỉ lễ từ {@code from} đến hết {@code to}. */
    Set<LocalDate> closedDates(LocalDate from, LocalDate to);
}

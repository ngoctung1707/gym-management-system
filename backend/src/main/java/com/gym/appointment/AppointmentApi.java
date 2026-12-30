package com.gym.appointment;

import java.time.LocalDate;
import java.util.List;

/** Phần của module {@code appointment} cho module khác gọi. */
public interface AppointmentApi {

    /** Hội viên còn phân công chưa kết thúc dù ngày cuối đã qua khi sang {@code date}. */
    List<Long> membersWithOverdueAssignment(LocalDate date);

    /**
     * Kết thúc phân công đã qua ngày cuối của một hội viên, trong một transaction riêng. Chạy lại không đổi gì.
     *
     * @return {@code false} khi không còn gì phải làm
     */
    boolean endOverdueAssignment(long memberId, LocalDate date);
}

package com.gym.plan.domain;

import java.time.LocalDate;
import java.util.Set;

/**
 * Một buổi tập trong tuần, vừa đủ để tính lùi lịch.
 *
 * @param reason {@code null} khi không có lý do
 * @param fromId buổi bị lỡ mà buổi này thay thế, {@code null} với buổi gốc
 */
public record WeekSession(
        String id,
        LocalDate date,
        SessionType type,
        SessionStatus status,
        SessionStatusReason reason,
        Set<String> muscles,
        String fromId) {

    public WeekSession {
        muscles = Set.copyOf(muscles);
    }

    boolean isPlannedSelf() {
        return type == SessionType.SELF && status == SessionStatus.PLANNED;
    }

    /** Buổi đã tập hoặc sẽ tập. */
    boolean takesPlace() {
        return status == SessionStatus.PLANNED || status == SessionStatus.ATTENDED;
    }

    WeekSession movedTo(LocalDate newDate) {
        return new WeekSession(id, newDate, type, status, reason, muscles, fromId);
    }

    WeekSession closedAs(SessionStatus newStatus, SessionStatusReason newReason) {
        return new WeekSession(id, date, type, newStatus, newReason, muscles, fromId);
    }

    WeekSession replacement(String newId, LocalDate newDate) {
        return new WeekSession(newId, newDate, type, SessionStatus.PLANNED, null, muscles, id);
    }
}

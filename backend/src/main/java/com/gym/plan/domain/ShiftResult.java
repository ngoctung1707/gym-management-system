package com.gym.plan.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Những thay đổi phải lưu khi một buổi bị lỡ hoặc rơi vào ngày nghỉ.
 *
 * @param obstacle vì sao không lùi được, {@code null} khi lùi được
 * @param missed trạng thái mới của buổi bị lỡ
 * @param created buổi mới thay buổi bị lỡ, lấy bài từ kế hoạch; {@code null} khi không lùi
 * @param moved các buổi sau đổi {@code scheduledDate}
 * @param skipped buổi cuối bị đẩy ra khỏi tuần; {@code null} khi không lùi
 */
public record ShiftResult(
        Obstacle obstacle, Closing missed, Replacement created, List<Move> moved, Closing skipped) {

    public ShiftResult {
        moved = List.copyOf(moved);
    }

    public boolean shifted() {
        return obstacle == null;
    }

    /** Các buổi của tuần sau khi áp dụng thay đổi. Không sửa {@code week}. */
    public List<WeekSession> applyTo(List<WeekSession> week, String newId) {
        Map<String, LocalDate> newDates =
                moved.stream().collect(Collectors.toMap(Move::sessionId, Move::date));
        List<WeekSession> result = new ArrayList<>();
        WeekSession replacement = null;
        for (WeekSession session : week) {
            if (session.id().equals(missed.sessionId())) {
                result.add(session.closedAs(missed.status(), missed.reason()));
                replacement = shifted() ? session.replacement(newId, created.date()) : null;
            } else if (skipped != null && session.id().equals(skipped.sessionId())) {
                result.add(session.closedAs(skipped.status(), skipped.reason()));
            } else {
                result.add(session.movedTo(newDates.getOrDefault(session.id(), session.date())));
            }
        }
        if (replacement != null) {
            result.add(replacement);
        }
        return result;
    }

    public enum Obstacle {
        /** Trong tuần không còn ngày tập nào phía sau. */
        NO_TRAINING_DAY_LEFT,
        /** Lùi sẽ có hai buổi chung nhóm cơ ở hai ngày liền kề (BR-40). */
        RECOVERY_CONFLICT
    }

    public record Closing(String sessionId, SessionStatus status, SessionStatusReason reason) {
    }

    public record Replacement(String fromId, LocalDate date) {
    }

    public record Move(String sessionId, LocalDate date) {
    }
}

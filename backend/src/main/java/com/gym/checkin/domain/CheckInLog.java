package com.gym.checkin.domain;

import com.gym.checkin.CheckInMethod;
import com.gym.checkin.RejectionReason;
import java.time.Instant;
import java.util.List;

/** Nhật ký gộp {@code check_in} và {@code check_in_rejection}, chỉ đọc. */
public interface CheckInLog {

    /**
     * Mới nhất đứng trước.
     *
     * @param result {@code null} thì lấy cả hai
     */
    List<Entry> find(Period period, CheckInResult result, int limit, long offset);

    long count(Period period, CheckInResult result);

    /** Từ {@code from} tới trước {@code to}. */
    record Period(Instant from, Instant to) {
    }

    /**
     * @param memberId {@code null} khi không biết là ai
     * @param reason chỉ có ở lượt bị từ chối
     * @param note lý do của lượt thủ công
     */
    record Entry(
            Instant occurredAt,
            CheckInMethod method,
            Long memberId,
            RejectionReason reason,
            String note,
            String kioskName) {
    }
}

package com.gym.membership.domain;

import com.gym.membership.MembershipStatus;
import java.time.LocalDate;

/**
 * Ngày hiệu lực của gói vừa mua (05 mục 10).
 *
 * @param endDate ngày cuối còn hiệu lực
 */
public record MembershipDates(LocalDate startDate, LocalDate endDate, MembershipStatus status) {

    /**
     * Gói hiện tại còn hạn đến hết hôm nay thì gói mới nối tiếp từ ngày sau.
     *
     * @param currentEndDate ngày cuối của gói hiện tại, {@code null} nếu không có
     */
    public static MembershipDates of(LocalDate today, LocalDate currentEndDate, int durationDays) {
        boolean renewal = currentEndDate != null && !currentEndDate.isBefore(today);
        LocalDate start = renewal ? currentEndDate.plusDays(1) : today;
        return new MembershipDates(
                start,
                start.plusDays(durationDays - 1L),
                renewal ? MembershipStatus.UPCOMING : MembershipStatus.ACTIVE);
    }
}

package com.gym.membership;

import java.time.LocalDate;

/**
 * Gói đã hết hạn. Phát trong transaction của thao tác gốc: người nghe lỗi thì thao tác cũng bị hủy.
 *
 * @param endDate ngày cuối còn hiệu lực
 * @param replaced hội viên đã có ngay gói khác đang hiệu lực, nên BR-42 không áp dụng
 */
public record MembershipEnded(long memberId, long membershipId, LocalDate endDate, boolean replaced) {
}

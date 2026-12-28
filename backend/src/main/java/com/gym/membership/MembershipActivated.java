package com.gym.membership;

import java.time.LocalDate;

/** Gói bắt đầu có hiệu lực. Phát trong transaction của thao tác gốc: người nghe lỗi thì thao tác cũng bị hủy. */
public record MembershipActivated(long memberId, long membershipId, LocalDate startDate, LocalDate endDate) {
}

package com.gym.membership;

/**
 * Hội viên có vào phòng tập được không, xét theo gói.
 *
 * @param status {@code ACTIVE} là vào được. Khác đi là lý do chưa vào được: {@code PAUSED}, {@code UPCOMING},
 *         {@code EXPIRED}; {@code null} khi chưa từng có gói nào có hiệu lực (gói chờ thanh toán, đã hủy không tính)
 * @param active gói đang hiệu lực, chỉ có khi {@code status} là {@code ACTIVE}
 */
public record MembershipStanding(MembershipStatus status, MembershipInfo active) {
}

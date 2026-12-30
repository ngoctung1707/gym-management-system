package com.gym.membership.application;

import com.gym.membership.domain.PtSessionBalance;

/**
 * Các gói chưa kết thúc của hội viên. Phần nào không có thì {@code null}.
 *
 * @param daysLeft số ngày còn lại sau hôm nay; ngày cuối là 0
 * @param trainerName huấn luyện viên đang phụ trách
 */
public record CurrentMembershipView(
        MembershipView active,
        MembershipView upcoming,
        MembershipView pending,
        Integer daysLeft,
        PtBalance ptBalance,
        String trainerName) {

    public record PtBalance(int total, int used, int reserved, int available) {

        static PtBalance of(PtSessionBalance balance) {
            return new PtBalance(balance.total(), balance.used(), balance.reserved(), balance.available());
        }
    }
}

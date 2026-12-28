package com.gym.membership.api;

import com.gym.membership.application.CurrentMembershipView;
import com.gym.membership.application.CurrentMembershipView.PtBalance;

/**
 * Schema {@code CurrentMembership}.
 *
 * @param trainerName luôn {@code null} tới khi có phân công PT (T1-04)
 */
record CurrentMembershipResponse(
        MembershipResponse active,
        MembershipResponse upcoming,
        MembershipResponse pending,
        Integer daysLeft,
        PtBalance ptBalance,
        String trainerName) {

    static CurrentMembershipResponse of(CurrentMembershipView view) {
        return new CurrentMembershipResponse(
                MembershipResponse.of(view.active()),
                MembershipResponse.of(view.upcoming()),
                MembershipResponse.of(view.pending()),
                view.daysLeft(),
                view.ptBalance(),
                null);
    }
}

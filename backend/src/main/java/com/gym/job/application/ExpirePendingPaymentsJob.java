package com.gym.job.application;

import com.gym.job.domain.JobName;
import com.gym.membership.MembershipApi;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/** Mỗi phút: hủy gói quá hạn thanh toán (BR-02). */
@Component
class ExpirePendingPaymentsJob implements ScheduledJob {

    private final MembershipApi memberships;

    ExpirePendingPaymentsJob(MembershipApi memberships) {
        this.memberships = memberships;
    }

    @Override
    public JobName name() {
        return JobName.EXPIRE_PENDING_PAYMENTS;
    }

    /** Hạn thanh toán là một mốc giờ nên so với giờ hiện tại của {@code Clock}, không so với {@code businessDate}. */
    @Override
    public JobResult run(LocalDate businessDate) {
        return JobResult.forEachMember(memberships.membersWithOverduePayment(), memberships::cancelOverduePayment);
    }
}

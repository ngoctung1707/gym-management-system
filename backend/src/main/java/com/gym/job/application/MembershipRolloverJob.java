package com.gym.job.application;

import com.gym.job.domain.JobName;
import com.gym.membership.MembershipApi;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/**
 * 00:05: chuyển trạng thái gói (UC-PKG-08). Phân công PT, nhắc sắp hết hạn, bản nháp và đề xuất quá hạn do các việc sau
 * bổ sung.
 */
@Component
class MembershipRolloverJob implements ScheduledJob {

    private final MembershipApi memberships;

    MembershipRolloverJob(MembershipApi memberships) {
        this.memberships = memberships;
    }

    @Override
    public JobName name() {
        return JobName.MEMBERSHIP_ROLLOVER;
    }

    @Override
    public JobResult run(LocalDate businessDate) {
        return JobResult.forEachMember(
                memberships.membersToRollOver(businessDate), id -> memberships.rollOver(id, businessDate));
    }
}

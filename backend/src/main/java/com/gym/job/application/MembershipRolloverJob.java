package com.gym.job.application;

import com.gym.appointment.AppointmentApi;
import com.gym.job.domain.JobName;
import com.gym.membership.MembershipApi;
import com.gym.plan.PlanApi;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/**
 * 00:05: chuyển trạng thái gói, rồi kết thúc phân công PT quá hạn (UC-PKG-08), rồi lưu trữ bản nháp kế hoạch
 * quá hạn. Nhắc sắp hết hạn gói và đề xuất quá hạn do các việc sau bổ sung.
 *
 * <p>Gói hết hạn thì phân công đã kết thúc theo sự kiện. Bước thứ hai dọn phần còn sót: gói đổi trạng thái mà không phát
 * sự kiện, hoặc bước một lỗi ở người đó.
 */
@Component
class MembershipRolloverJob implements ScheduledJob {

    private final MembershipApi memberships;
    private final AppointmentApi appointments;
    private final PlanApi plans;

    MembershipRolloverJob(MembershipApi memberships, AppointmentApi appointments, PlanApi plans) {
        this.memberships = memberships;
        this.appointments = appointments;
        this.plans = plans;
    }

    @Override
    public JobName name() {
        return JobName.MEMBERSHIP_ROLLOVER;
    }

    @Override
    public JobResult run(LocalDate businessDate) {
        JobResult rolledOver = JobResult.forEachMember(
                memberships.membersToRollOver(businessDate), id -> memberships.rollOver(id, businessDate));
        return rolledOver.and(JobResult.forEachMember(
                appointments.membersWithOverdueAssignment(businessDate),
                id -> appointments.endOverdueAssignment(id, businessDate)))
                .and(JobResult.forEachMember(plans.membersWithExpiredDraft(), plans::archiveExpiredDraft));
    }
}

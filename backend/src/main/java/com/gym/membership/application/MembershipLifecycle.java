package com.gym.membership.application;

import com.gym.config.GymCalendar;
import com.gym.membership.MembershipActivated;
import com.gym.membership.MembershipApi;
import com.gym.membership.domain.Membership;
import com.gym.membership.domain.MembershipDates;
import com.gym.membership.domain.MembershipRepository;
import com.gym.membership.domain.MembershipStatus;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Vòng đời gói do thanh toán và tác vụ định kỳ điều khiển. Mọi thao tác khóa {@code member} trước rồi mới đọc gói, theo
 * thứ tự khóa chung ở 01 mục 9.
 */
@Service
class MembershipLifecycle implements MembershipApi {

    private final MembershipRepository memberships;
    private final MembershipTransitions transitions;
    private final ProfileApi profiles;
    private final GymCalendar calendar;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    MembershipLifecycle(
            MembershipRepository memberships,
            MembershipTransitions transitions,
            ProfileApi profiles,
            GymCalendar calendar,
            ApplicationEventPublisher events,
            Clock clock) {
        this.memberships = memberships;
        this.transitions = transitions;
        this.profiles = profiles;
        this.calendar = calendar;
        this.events = events;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean activatePaid(long membershipId) {
        long memberId = memberships.findMemberId(membershipId).orElseThrow();
        profiles.lockMember(memberId);
        LocalDate today = calendar.today();
        transitions.advance(memberId, today);

        List<Membership> open = memberships.lockOpen(memberId);
        Membership paid = open.stream()
                .filter(m -> m.id() == membershipId && m.status() == MembershipStatus.PENDING_PAYMENT)
                .findFirst()
                .orElse(null);
        if (paid == null || open.stream().anyMatch(m -> m.status() == MembershipStatus.UPCOMING)) {
            return false;
        }
        LocalDate currentEnd =
                open.stream().filter(Membership::isCurrent).map(Membership::endDate).findFirst().orElse(null);
        paid.activate(MembershipDates.of(today, currentEnd, paid.durationDays()), clock.instant());
        memberships.flush();
        if (paid.status() == MembershipStatus.ACTIVE) {
            events.publishEvent(new MembershipActivated(memberId, paid.id(), paid.startDate(), paid.endDate()));
        }
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> membersToRollOver(LocalDate date) {
        return memberships.findMembersToRollOver(date);
    }

    @Override
    @Transactional
    public boolean rollOver(long memberId, LocalDate date) {
        profiles.lockMember(memberId);
        return transitions.advance(memberId, date);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> membersWithOverduePayment() {
        return memberships.findMembersWithOverduePayment(clock.instant());
    }

    @Override
    @Transactional
    public boolean cancelOverduePayment(long memberId) {
        profiles.lockMember(memberId);
        return transitions.cancelOverdue(memberId);
    }
}

package com.gym.membership.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.GymCalendar;
import com.gym.membership.MembershipActivated;
import com.gym.membership.MembershipApi;
import com.gym.membership.MembershipInfo;
import com.gym.membership.MembershipStanding;
import com.gym.membership.MembershipStatus;
import com.gym.membership.TrainerMembership;
import com.gym.membership.domain.Membership;
import com.gym.membership.domain.MembershipDates;
import com.gym.membership.domain.MembershipPackage;
import com.gym.membership.domain.MembershipPackageRepository;
import com.gym.membership.domain.MembershipRepository;
import com.gym.membership.domain.PackageTerms;
import com.gym.membership.domain.PtSessionBalance;
import com.gym.membership.domain.PtSessionBalanceRepository;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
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

    private static final String REPLACED_AT_COUNTER = "Đã mua gói tại quầy";

    private final MembershipRepository memberships;
    private final MembershipPackageRepository packages;
    private final PtSessionBalanceRepository balances;
    private final MembershipTransitions transitions;
    private final PreferredTrainer preferredTrainer;
    private final ProfileApi profiles;
    private final GymCalendar calendar;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    MembershipLifecycle(
            MembershipRepository memberships,
            MembershipPackageRepository packages,
            PtSessionBalanceRepository balances,
            MembershipTransitions transitions,
            PreferredTrainer preferredTrainer,
            ProfileApi profiles,
            GymCalendar calendar,
            ApplicationEventPublisher events,
            Clock clock) {
        this.memberships = memberships;
        this.packages = packages;
        this.balances = balances;
        this.transitions = transitions;
        this.preferredTrainer = preferredTrainer;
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
        publishIfActive(paid);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MembershipInfo> find(long membershipId) {
        return memberships.findById(membershipId).map(MembershipLifecycle::infoOf);
    }

    @Override
    @Transactional(readOnly = true)
    public long memberOf(long membershipId) {
        return memberships.findMemberId(membershipId).orElseThrow();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CounterSale sellAtCounter(long memberId, long packageId, Long preferredTrainerId, long soldById) {
        profiles.lockMember(memberId);
        LocalDate today = calendar.today();
        transitions.advance(memberId, today);

        MembershipPackage chosen = packages.findById(packageId)
                .filter(MembershipPackage::isOnSale)
                .orElseThrow(() -> new BusinessException(ErrorCode.PACKAGE_UNAVAILABLE));
        if (chosen.includesTrainer() && !profiles.findMember(memberId).orElseThrow().appEligible()) {
            throw new BusinessException(ErrorCode.PT_PACKAGE_NOT_ALLOWED);
        }
        preferredTrainer.check(preferredTrainerId, chosen, false);
        List<Membership> open = memberships.lockOpen(memberId);
        if (open.stream().anyMatch(m -> m.status() == MembershipStatus.UPCOMING)) {
            throw new BusinessException(ErrorCode.UPCOMING_MEMBERSHIP_EXISTS);
        }
        Instant now = clock.instant();
        Membership pending = open.stream()
                .filter(m -> m.status() == MembershipStatus.PENDING_PAYMENT)
                .findFirst()
                .orElse(null);
        if (pending != null) {
            pending.cancel(REPLACED_AT_COUNTER, now);
        }

        Membership current = open.stream().filter(Membership::isCurrent).findFirst().orElse(null);
        MembershipDates dates =
                MembershipDates.of(today, current == null ? null : current.endDate(), chosen.terms().durationDays());
        Membership sold = Membership.register(
                memberId,
                chosen,
                current == null ? null : current.id(),
                preferredTrainerId,
                dates,
                null,
                soldById,
                now);
        sold.activate(dates, now);
        memberships.save(sold);
        if (chosen.includesTrainer()) {
            balances.save(new PtSessionBalance(sold.id(), chosen.terms().ptSessionCount()));
        }
        memberships.flush();
        publishIfActive(sold);
        return new CounterSale(infoOf(sold), pending == null ? null : pending.id());
    }

    private void publishIfActive(Membership paid) {
        if (paid.status() == MembershipStatus.ACTIVE) {
            events.publishEvent(
                    new MembershipActivated(paid.memberId(), paid.id(), paid.startDate(), paid.endDate()));
        }
    }

    /** Gọi trong transaction: nội dung gói được nạp khi cần. */
    private static MembershipInfo infoOf(Membership membership) {
        PackageTerms terms = membership.membershipPackage().terms();
        return new MembershipInfo(
                membership.id(),
                membership.memberId(),
                new MembershipInfo.PackageInfo(
                        membership.membershipPackage().id(),
                        terms.name(),
                        terms.description(),
                        terms.durationDays(),
                        terms.price(),
                        terms.ptSessionCount(),
                        terms.maxFreezeDays()),
                membership.status(),
                membership.price(),
                membership.startDate(),
                membership.endDate(),
                membership.paymentDeadline(),
                membership.previousId(),
                membership.cancelReason(),
                membership.createdAt());
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<MembershipInfo> lockActive(long memberId) {
        return Optional.ofNullable(lockStanding(memberId).active());
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public MembershipStanding lockStanding(long memberId) {
        profiles.lockMember(memberId);
        transitions.advance(memberId, calendar.today());
        List<Membership> open = memberships.lockOpen(memberId);
        for (MembershipStatus status :
                List.of(MembershipStatus.ACTIVE, MembershipStatus.PAUSED, MembershipStatus.UPCOMING)) {
            Membership found = open.stream().filter(m -> m.status() == status).findFirst().orElse(null);
            if (found != null) {
                return new MembershipStanding(status, status == MembershipStatus.ACTIVE ? infoOf(found) : null);
            }
        }
        boolean expired = memberships.existsByMemberIdAndStatus(memberId, MembershipStatus.EXPIRED);
        return new MembershipStanding(expired ? MembershipStatus.EXPIRED : null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean includesTrainer(long membershipId) {
        return balances.existsByMembershipId(membershipId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainerMembership> withTrainerOn(LocalDate date) {
        return memberships.findWithTrainerOn(date);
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

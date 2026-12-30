package com.gym.membership.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.GymCalendar;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.membership.MembershipStatus;
import com.gym.membership.application.CurrentMembershipView.PtBalance;
import com.gym.membership.domain.Membership;
import com.gym.membership.domain.MembershipDates;
import com.gym.membership.domain.MembershipPackage;
import com.gym.membership.domain.MembershipPackageRepository;
import com.gym.membership.domain.MembershipRepository;
import com.gym.membership.domain.PtSessionBalance;
import com.gym.membership.domain.PtSessionBalanceRepository;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gói của chính người đang đăng nhập. Tài khoản không phải hội viên thì coi như không có dữ liệu. */
@Service
public class MembershipService {

    private static final String CANCELLED_BY_MEMBER = "Hội viên hủy";

    private final MembershipRepository memberships;
    private final MembershipPackageRepository packages;
    private final PtSessionBalanceRepository balances;
    private final MembershipTransitions transitions;
    private final PreferredTrainer preferredTrainer;
    private final ProfileApi profiles;
    private final SettingService settings;
    private final GymCalendar calendar;
    private final Clock clock;

    MembershipService(
            MembershipRepository memberships,
            MembershipPackageRepository packages,
            PtSessionBalanceRepository balances,
            MembershipTransitions transitions,
            PreferredTrainer preferredTrainer,
            ProfileApi profiles,
            SettingService settings,
            GymCalendar calendar,
            Clock clock) {
        this.memberships = memberships;
        this.packages = packages;
        this.balances = balances;
        this.transitions = transitions;
        this.preferredTrainer = preferredTrainer;
        this.profiles = profiles;
        this.settings = settings;
        this.calendar = calendar;
        this.clock = clock;
    }

    /**
     * Đăng ký hoặc gia hạn (BR-01, 02, 43): giữ giá và số buổi PT, chờ thanh toán.
     *
     * @param preferredTrainerId {@code null} nếu hội viên không có nguyện vọng
     */
    @Transactional
    public MembershipView register(long userId, long packageId, Long preferredTrainerId) {
        long memberId = memberOf(userId);
        profiles.lockMember(memberId);
        LocalDate today = calendar.today();
        transitions.advance(memberId, today);
        transitions.cancelOverdue(memberId);

        MembershipPackage chosen = packages.findById(packageId)
                .filter(MembershipPackage::isOnSale)
                .orElseThrow(() -> new BusinessException(ErrorCode.PACKAGE_UNAVAILABLE));
        preferredTrainer.check(preferredTrainerId, chosen, true);
        List<Membership> open = memberships.lockOpen(memberId);
        if (find(open, m -> m.status() == MembershipStatus.PENDING_PAYMENT) != null) {
            throw new BusinessException(ErrorCode.PENDING_MEMBERSHIP_EXISTS);
        }
        if (find(open, m -> m.status() == MembershipStatus.UPCOMING) != null) {
            throw new BusinessException(ErrorCode.UPCOMING_MEMBERSHIP_EXISTS);
        }

        Membership current = find(open, Membership::isCurrent);
        Instant now = clock.instant();
        Duration timeout = Duration.ofMinutes(settings.getInt(SettingKey.PAYMENT_PENDING_TIMEOUT_MINUTES));
        Membership membership = memberships.save(Membership.register(
                memberId,
                chosen,
                current == null ? null : current.id(),
                preferredTrainerId,
                MembershipDates.of(today, current == null ? null : current.endDate(), chosen.terms().durationDays()),
                now.plus(timeout),
                userId,
                now));
        if (chosen.includesTrainer()) {
            balances.save(new PtSessionBalance(membership.id(), chosen.terms().ptSessionCount()));
        }
        return MembershipView.of(membership);
    }

    /** Chỉ hủy được khi còn chờ thanh toán. Gói của người khác coi như không có. */
    @Transactional
    public MembershipView cancel(long userId, long membershipId) {
        long memberId = memberOf(userId);
        profiles.lockMember(memberId);
        Membership membership = memberships.lockOwned(membershipId, memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        membership.cancel(CANCELLED_BY_MEMBER, clock.instant());
        return MembershipView.of(membership);
    }

    /** Gói quá ngày cuối mà tác vụ chưa chạy tới thì không còn tính là đang dùng. */
    @Transactional(readOnly = true)
    public CurrentMembershipView current(long userId) {
        LocalDate today = calendar.today();
        long memberId = memberOf(userId);
        List<Membership> open = memberships.findOpen(memberId);
        Membership active = find(open, m -> m.isCurrent() && !m.isOutdated(today));
        return new CurrentMembershipView(
                view(active),
                view(find(open, m -> m.status() == MembershipStatus.UPCOMING)),
                view(find(open, m -> m.status() == MembershipStatus.PENDING_PAYMENT)),
                active == null ? null : (int) ChronoUnit.DAYS.between(today, active.endDate()),
                active == null ? null : balances.findByMembershipId(active.id()).map(PtBalance::of).orElse(null),
                active == null ? null : profiles.currentTrainerName(memberId).orElse(null));
    }

    private long memberOf(long userId) {
        return profiles.findMemberId(userId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private static Membership find(List<Membership> open, Predicate<Membership> condition) {
        return open.stream().filter(condition).findFirst().orElse(null);
    }

    private static MembershipView view(Membership membership) {
        return membership == null ? null : MembershipView.of(membership);
    }
}

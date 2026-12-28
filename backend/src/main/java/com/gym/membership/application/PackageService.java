package com.gym.membership.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.GymCalendar;
import com.gym.membership.domain.Membership;
import com.gym.membership.domain.MembershipDates;
import com.gym.membership.domain.MembershipPackage;
import com.gym.membership.domain.MembershipPackageRepository;
import com.gym.membership.domain.MembershipRepository;
import com.gym.membership.domain.MembershipRepository.PackageUsage;
import com.gym.membership.domain.MembershipStatus;
import com.gym.membership.domain.PackageStatus;
import com.gym.membership.domain.PackageTerms;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Danh mục gói: phần bán ra (UC-PKG-01) và phần Admin quản lý (UC-PKG-07). */
@Service
public class PackageService {

    private final MembershipPackageRepository packages;
    private final MembershipRepository memberships;
    private final ProfileApi profiles;
    private final GymCalendar calendar;
    private final Clock clock;

    PackageService(
            MembershipPackageRepository packages,
            MembershipRepository memberships,
            ProfileApi profiles,
            GymCalendar calendar,
            Clock clock) {
        this.packages = packages;
        this.memberships = memberships;
        this.profiles = profiles;
        this.calendar = calendar;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PackageView> onSale() {
        return packages.findAllInOrder().stream()
                .filter(MembershipPackage::isOnSale)
                .map(PackageView::of)
                .toList();
    }

    /**
     * Gói đã ẩn coi như không có.
     *
     * @param userId người đang xem, {@code null} khi chưa đăng nhập
     */
    @Transactional(readOnly = true)
    public PackageOffer offer(long packageId, Long userId) {
        MembershipPackage chosen = packages.findById(packageId)
                .filter(MembershipPackage::isOnSale)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        PackageView view = PackageView.of(chosen);
        Long memberId = userId == null ? null : profiles.findMemberId(userId).orElse(null);
        if (memberId == null) {
            return new PackageOffer(view, null, null);
        }
        List<Membership> open = memberships.findOpen(memberId);
        if (open.stream().anyMatch(m -> m.status() == MembershipStatus.UPCOMING)) {
            return new PackageOffer(view, null, null);
        }
        LocalDate currentEnd =
                open.stream().filter(Membership::isCurrent).map(Membership::endDate).findFirst().orElse(null);
        MembershipDates dates = MembershipDates.of(calendar.today(), currentEnd, view.terms().durationDays());
        return new PackageOffer(view, dates.startDate(), dates.endDate());
    }

    /** @param status {@code null} là mọi trạng thái */
    @Transactional(readOnly = true)
    public List<PackageUsageView> list(PackageStatus status) {
        Map<Long, Long> usage = usage();
        return packages.findAllInOrder().stream()
                .filter(p -> status == null || p.status() == status)
                .map(p -> new PackageUsageView(PackageView.of(p), usage.getOrDefault(p.id(), 0L)))
                .toList();
    }

    @Transactional
    public PackageUsageView create(PackageTerms terms) {
        return new PackageUsageView(PackageView.of(packages.save(new MembershipPackage(terms, clock.instant()))), 0);
    }

    /** Gói đã bán và gói đang chờ thanh toán giữ nguyên giá, ngày, số buổi PT. */
    @Transactional
    public PackageUsageView update(long packageId, PackageTerms terms) {
        MembershipPackage found = find(packageId);
        found.revise(terms);
        return withUsage(found);
    }

    @Transactional
    public PackageUsageView setStatus(long packageId, PackageStatus status) {
        MembershipPackage found = find(packageId);
        switch (status) {
            case ACTIVE -> found.show();
            case HIDDEN -> found.hide();
        }
        return withUsage(found);
    }

    private MembershipPackage find(long packageId) {
        return packages.findById(packageId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private PackageUsageView withUsage(MembershipPackage found) {
        return new PackageUsageView(PackageView.of(found), usage().getOrDefault(found.id(), 0L));
    }

    private Map<Long, Long> usage() {
        return memberships.countCurrentByPackage().stream()
                .collect(Collectors.toMap(PackageUsage::getPackageId, PackageUsage::getMembers));
    }
}

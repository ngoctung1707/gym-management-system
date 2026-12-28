package com.gym.membership.api;

import com.gym.membership.application.PackageUsageView;
import com.gym.membership.domain.PackageStatus;

/** Schema {@code AdminPackage}. */
record AdminPackageResponse(
        long id,
        String name,
        String description,
        int durationDays,
        long price,
        int ptSessionCount,
        int maxFreezeDays,
        PackageStatus status,
        long activeMemberCount) {

    static AdminPackageResponse of(PackageUsageView view) {
        var terms = view.membershipPackage().terms();
        return new AdminPackageResponse(
                view.membershipPackage().id(),
                terms.name(),
                terms.description(),
                terms.durationDays(),
                terms.price(),
                terms.ptSessionCount(),
                terms.maxFreezeDays(),
                view.membershipPackage().status(),
                view.activeMemberCount());
    }
}

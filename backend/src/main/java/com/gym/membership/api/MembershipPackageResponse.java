package com.gym.membership.api;

import com.gym.membership.application.PackageView;

/** Schema {@code MembershipPackage}. */
record MembershipPackageResponse(
        long id, String name, String description, int durationDays, long price, int ptSessionCount, int maxFreezeDays) {

    static MembershipPackageResponse of(PackageView view) {
        var terms = view.terms();
        return new MembershipPackageResponse(
                view.id(),
                terms.name(),
                terms.description(),
                terms.durationDays(),
                terms.price(),
                terms.ptSessionCount(),
                terms.maxFreezeDays());
    }
}

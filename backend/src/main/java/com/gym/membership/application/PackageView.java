package com.gym.membership.application;

import com.gym.membership.domain.MembershipPackage;
import com.gym.membership.domain.PackageStatus;
import com.gym.membership.domain.PackageTerms;

public record PackageView(long id, PackageTerms terms, PackageStatus status) {

    static PackageView of(MembershipPackage membershipPackage) {
        return new PackageView(membershipPackage.id(), membershipPackage.terms(), membershipPackage.status());
    }
}

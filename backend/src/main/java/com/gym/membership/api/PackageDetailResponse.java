package com.gym.membership.api;

import com.gym.membership.application.PackageOffer;
import java.time.LocalDate;

/** Schema {@code PackageDetail}. */
record PackageDetailResponse(
        long id,
        String name,
        String description,
        int durationDays,
        long price,
        int ptSessionCount,
        int maxFreezeDays,
        LocalDate expectedStartDate,
        LocalDate expectedEndDate) {

    static PackageDetailResponse of(PackageOffer offer) {
        var terms = offer.membershipPackage().terms();
        return new PackageDetailResponse(
                offer.membershipPackage().id(),
                terms.name(),
                terms.description(),
                terms.durationDays(),
                terms.price(),
                terms.ptSessionCount(),
                terms.maxFreezeDays(),
                offer.expectedStartDate(),
                offer.expectedEndDate());
    }
}

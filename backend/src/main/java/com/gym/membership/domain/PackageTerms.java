package com.gym.membership.domain;

/** Nội dung gói do Admin nhập. */
public record PackageTerms(
        String name, String description, int durationDays, long price, int ptSessionCount, int maxFreezeDays) {
}

package com.gym.membership.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;

@Entity
public class MembershipPackage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;
    private int durationDays;
    private long price;
    private int ptSessionCount;
    private int maxFreezeDays;

    @Enumerated(EnumType.STRING)
    private PackageStatus status;

    private Instant createdAt;

    protected MembershipPackage() {
    }

    public MembershipPackage(PackageTerms terms, Instant now) {
        revise(terms);
        this.status = PackageStatus.ACTIVE;
        this.createdAt = now;
    }

    /** Không ảnh hưởng gói đã bán: {@link Membership} giữ riêng giá, ngày và số buổi PT. */
    public void revise(PackageTerms terms) {
        this.name = terms.name();
        this.description = terms.description();
        this.durationDays = terms.durationDays();
        this.price = terms.price();
        this.ptSessionCount = terms.ptSessionCount();
        this.maxFreezeDays = terms.maxFreezeDays();
    }

    public void show() {
        status = PackageStatus.ACTIVE;
    }

    public void hide() {
        status = PackageStatus.HIDDEN;
    }

    public boolean isOnSale() {
        return status == PackageStatus.ACTIVE;
    }

    public boolean includesTrainer() {
        return ptSessionCount > 0;
    }

    public Long id() {
        return id;
    }

    public PackageTerms terms() {
        return new PackageTerms(name, description, durationDays, price, ptSessionCount, maxFreezeDays);
    }

    public PackageStatus status() {
        return status;
    }
}

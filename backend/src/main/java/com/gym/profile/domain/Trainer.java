package com.gym.profile.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Họ tên, liên hệ và trạng thái khóa nằm ở tài khoản. */
@Entity
public class Trainer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private Long userId;

    private String bio;
    private String specialties;
    private String certificates;
    private Short experienceYears;
    private short maxMembers;
    private boolean isPublic;

    protected Trainer() {
    }

    public Trainer(Long userId, TrainerDetails details) {
        this.userId = userId;
        update(details);
    }

    public final void update(TrainerDetails details) {
        bio = details.bio();
        specialties = details.specialties();
        certificates = details.certificates();
        experienceYears = details.experienceYears() == null ? null : details.experienceYears().shortValue();
        maxMembers = (short) details.maxMembers();
        isPublic = details.isPublic();
    }

    public Long id() {
        return id;
    }

    public Long userId() {
        return userId;
    }

    public TrainerDetails details() {
        return new TrainerDetails(
                bio,
                specialties,
                certificates,
                experienceYears == null ? null : experienceYears.intValue(),
                maxMembers,
                isPublic);
    }
}

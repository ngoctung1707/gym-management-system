package com.gym.profile.api;

import com.gym.identity.AccountInfo;
import com.gym.profile.application.TrainerView;
import com.gym.profile.domain.TrainerDetails;

/**
 * Schema {@code TrainerRow}.
 *
 * @param avatarUrl luôn {@code null} tới khi có ảnh đại diện (T2-12)
 */
record TrainerRowResponse(
        long id,
        String fullName,
        String email,
        String phone,
        String avatarUrl,
        String specialties,
        String bio,
        String certificates,
        Integer experienceYears,
        int maxMembers,
        int memberCount,
        boolean isPublic,
        String status) {

    static TrainerRowResponse of(TrainerView view) {
        AccountInfo account = view.account();
        TrainerDetails details = view.details();
        return new TrainerRowResponse(
                view.trainerId(),
                account.fullName(),
                account.email(),
                account.phone(),
                null,
                details.specialties(),
                details.bio(),
                details.certificates(),
                details.experienceYears(),
                details.maxMembers(),
                view.memberCount(),
                details.isPublic(),
                account.status());
    }
}

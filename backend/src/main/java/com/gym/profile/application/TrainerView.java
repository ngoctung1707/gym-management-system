package com.gym.profile.application;

import com.gym.identity.AccountInfo;
import com.gym.profile.domain.TrainerDetails;

/** @param memberCount số học viên đang phụ trách */
public record TrainerView(long trainerId, AccountInfo account, TrainerDetails details, int memberCount) {
}

package com.gym.identity;

import java.util.Optional;

/** Do module {@code profile} cài đặt, cùng lý do với {@link MemberProfiles}. */
public interface TrainerProfiles {

    Optional<TrainerSummary> find(long userId);
}

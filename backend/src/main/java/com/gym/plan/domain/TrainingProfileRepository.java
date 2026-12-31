package com.gym.plan.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface TrainingProfileRepository extends Repository<TrainingProfile, Long> {

    TrainingProfile save(TrainingProfile profile);

    Optional<TrainingProfile> findByMemberId(Long memberId);

    List<TrainingProfile> findByMemberIdIn(Collection<Long> memberIds);

    boolean existsByMemberId(Long memberId);
}

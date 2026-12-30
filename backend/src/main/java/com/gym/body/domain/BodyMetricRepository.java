package com.gym.body.domain;

import java.time.Instant;
import java.util.List;
import org.springframework.data.repository.Repository;

public interface BodyMetricRepository extends Repository<BodyMetric, Long> {

    BodyMetric save(BodyMetric metric);

    boolean existsByMemberId(Long memberId);

    boolean existsByMemberIdAndMeasuredAt(Long memberId, Instant measuredAt);

    /** Mới nhất trước. */
    List<BodyMetric> findByMemberIdOrderByMeasuredAtDesc(Long memberId);
}

package com.gym.body.domain;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface BodyAssessmentRepository extends Repository<BodyAssessment, Long> {

    BodyAssessment save(BodyAssessment assessment);

    /** Đánh giá mới nhất theo id, không theo giờ: đồng hồ demo có thể lùi lại. */
    Optional<BodyAssessment> findFirstByMemberIdOrderByIdDesc(Long memberId);
}

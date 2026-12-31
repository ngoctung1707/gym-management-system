package com.gym.plan.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface TrainingGoalRepository extends Repository<TrainingGoal, Long> {

    Optional<TrainingGoal> findById(Long id);

    List<TrainingGoal> findByIdIn(Collection<Long> ids);

    /** Mục tiêu đang dùng, theo thứ tự hiển thị. */
    List<TrainingGoal> findByActiveTrueOrderBySortOrderAscIdAsc();
}

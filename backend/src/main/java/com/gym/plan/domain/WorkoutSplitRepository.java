package com.gym.plan.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface WorkoutSplitRepository extends Repository<WorkoutSplit, Long> {

    Optional<WorkoutSplit> findById(Long id);

    /** Kiểu lịch đang dùng. */
    List<WorkoutSplit> findByActiveTrueOrderById();
}

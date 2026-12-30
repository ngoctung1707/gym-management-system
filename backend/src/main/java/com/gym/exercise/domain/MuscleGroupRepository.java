package com.gym.exercise.domain;

import java.util.List;
import org.springframework.data.repository.Repository;

public interface MuscleGroupRepository extends Repository<MuscleGroup, Long> {

    List<MuscleGroup> findAllByOrderBySortOrder();
}

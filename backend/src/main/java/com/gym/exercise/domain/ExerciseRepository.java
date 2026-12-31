package com.gym.exercise.domain;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ExerciseRepository extends Repository<Exercise, Long> {

    Exercise save(Exercise exercise);

    void flush();

    Optional<Exercise> findById(Long id);

    /** Không theo thứ tự nào. */
    List<Exercise> findByIdIn(Collection<Long> ids);

    List<Exercise> findByStatus(ExerciseStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Exercise e where e.id = :id")
    Optional<Exercise> lockById(Long id);
}

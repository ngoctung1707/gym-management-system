package com.gym.exercise.domain;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface EquipmentRepository extends Repository<Equipment, Long> {

    List<Equipment> findByDeletedAtIsNull();

    List<Equipment> findByIdIn(Collection<Long> ids);

    /** Số bài đã công khai dùng từng thiết bị; thiết bị không có bài nào thì không có dòng. */
    @Query("""
            select equipmentId as equipmentId, count(e) as exercises
            from Exercise e join e.equipmentIds equipmentId
            where e.status = com.gym.exercise.domain.ExerciseStatus.PUBLISHED
            group by equipmentId""")
    List<Usage> countPublishedExercises();

    interface Usage {

        Long getEquipmentId();

        long getExercises();
    }
}

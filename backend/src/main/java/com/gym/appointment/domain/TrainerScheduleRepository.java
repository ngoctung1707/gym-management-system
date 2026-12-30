package com.gym.appointment.domain;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface TrainerScheduleRepository extends Repository<TrainerSchedule, Long> {

    /** Các ngày trong tuần có khung giờ lặp hằng tuần, không xét ngoại lệ theo ngày. */
    @Query("""
            select distinct s.trainerId as trainerId, s.dayOfWeek as dayOfWeek from TrainerSchedule s
            where s.dayOfWeek is not null and s.isAvailable = true""")
    List<WorkingDay> findWorkingDays();

    interface WorkingDay {

        Long getTrainerId();

        Short getDayOfWeek();
    }
}

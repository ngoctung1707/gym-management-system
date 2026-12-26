package com.gym.config.domain;

import java.time.LocalDate;
import java.util.Set;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface GymClosureRepository extends Repository<GymClosure, Long> {

    boolean existsByClosedOn(LocalDate date);

    @Query("select c.closedOn from GymClosure c where c.closedOn between :from and :to")
    Set<LocalDate> findDatesBetween(LocalDate from, LocalDate to);
}

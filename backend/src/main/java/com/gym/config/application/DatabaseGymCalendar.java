package com.gym.config.application;

import com.gym.config.GymCalendar;
import com.gym.config.domain.GymClosureRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
class DatabaseGymCalendar implements GymCalendar {

    private final Clock clock;
    private final GymClosureRepository closures;

    DatabaseGymCalendar(Clock clock, GymClosureRepository closures) {
        this.clock = clock;
        this.closures = closures;
    }

    @Override
    public LocalDate today() {
        return LocalDate.now(clock);
    }

    @Override
    public boolean isClosed(LocalDate date) {
        return closures.existsByClosedOn(date);
    }

    @Override
    public Set<LocalDate> closedDates(LocalDate from, LocalDate to) {
        return closures.findDatesBetween(from, to);
    }
}

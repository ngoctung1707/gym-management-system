package com.gym.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.TestcontainersConfiguration;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class GymCalendarTests {

    private static final LocalDate FIRST = LocalDate.of(2027, 2, 5);
    private static final LocalDate SECOND = LocalDate.of(2027, 2, 8);

    @Autowired
    private GymCalendar calendar;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void addClosures() {
        jdbc.update("INSERT INTO gym_closure(closed_on, reason) VALUES (?, 'Tết'), (?, 'Tết')", FIRST, SECOND);
    }

    @Test
    void ngayNghiLe() {
        assertThat(calendar.isClosed(FIRST)).isTrue();
        assertThat(calendar.isClosed(FIRST.plusDays(1))).isFalse();
    }

    @Test
    void khoangTinhCaHaiDau() {
        assertThat(calendar.closedDates(FIRST, SECOND)).containsExactlyInAnyOrder(FIRST, SECOND);
        assertThat(calendar.closedDates(FIRST.plusDays(1), SECOND)).containsExactly(SECOND);
        assertThat(calendar.closedDates(FIRST, SECOND.minusDays(1))).containsExactly(FIRST);
        assertThat(calendar.closedDates(FIRST.plusDays(1), SECOND.minusDays(1))).isEmpty();
    }
}

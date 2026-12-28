package com.gym.job.application;

import com.gym.config.GymCalendar;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;

/** Tự chạy các tác vụ mỗi phút, mỗi 15 phút, ở mọi cấu hình. Mỗi tác vụ một lịch riêng nên không chờ nhau. */
@Component
class RepeatingJobScheduler {

    private final JobRunner runner;
    private final GymCalendar calendar;
    private final TaskScheduler taskScheduler;

    RepeatingJobScheduler(JobRunner runner, GymCalendar calendar, TaskScheduler taskScheduler) {
        this.runner = runner;
        this.calendar = calendar;
        this.taskScheduler = taskScheduler;
    }

    @EventListener(ApplicationReadyEvent.class)
    void start() {
        runner.available().stream()
                .filter(name -> !name.isDaily())
                .forEach(name -> taskScheduler.scheduleWithFixedDelay(
                        () -> runner.run(name, calendar.today()), name.interval()));
    }
}

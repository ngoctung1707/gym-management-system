package com.gym.job.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/** WebSocket thêm bộ lập lịch riêng: tác vụ định kỳ vẫn phải có bộ của mình, đủ luồng. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SchedulerConfigurationTests {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private TaskScheduler taskScheduler;

    @Test
    void tacVuDinhKyCoBoLapLichRieng() {
        assertThat(taskScheduler).isInstanceOfSatisfying(ThreadPoolTaskScheduler.class, scheduler -> {
            assertThat(scheduler.getThreadNamePrefix()).isEqualTo("job-");
            assertThat(scheduler.getScheduledThreadPoolExecutor().getCorePoolSize()).isEqualTo(4);
        });
        assertThat(context.getBean("messageBrokerTaskScheduler")).isNotSameAs(taskScheduler);
    }
}

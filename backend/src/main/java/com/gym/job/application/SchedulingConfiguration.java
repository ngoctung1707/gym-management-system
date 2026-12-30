package com.gym.job.application;

import org.springframework.boot.task.ThreadPoolTaskSchedulerBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class SchedulingConfiguration {

    /**
     * Phải tự khai báo: WebSocket có bộ lập lịch riêng nên Spring Boot không tạo bean này nữa, tác vụ định kỳ sẽ chạy nhờ
     * trên luồng của WebSocket. Số luồng và tên lấy từ {@code spring.task.scheduling}.
     */
    @Bean
    @Primary
    ThreadPoolTaskScheduler taskScheduler(ThreadPoolTaskSchedulerBuilder builder) {
        return builder.build();
    }
}

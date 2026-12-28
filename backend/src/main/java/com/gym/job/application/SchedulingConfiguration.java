package com.gym.job.application;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Có {@code @EnableScheduling} thì Spring Boot mới tạo bean {@code taskScheduler}. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class SchedulingConfiguration {
}

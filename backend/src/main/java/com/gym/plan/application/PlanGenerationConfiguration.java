package com.gym.plan.application;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Phải tự khai báo: có WebSocket thì Spring Boot không tạo {@code applicationTaskExecutor}. Hai bean không phải ứng viên
 * mặc định, nên không phần nào khác vô tình dùng tới.
 */
@Configuration(proxyBeanMethods = false)
class PlanGenerationConfiguration {

    static final String GENERATIONS = "planGenerations";
    static final String AI_CALLS = "planAiCalls";

    /** Số kế hoạch soạn cùng lúc, yêu cầu tới sau thì xếp hàng. */
    static final int THREADS = 4;

    @Bean(name = GENERATIONS, defaultCandidate = false)
    ThreadPoolTaskExecutor planGenerations() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(THREADS);
        executor.setMaxPoolSize(THREADS);
        executor.setThreadNamePrefix("plan-");
        return executor;
    }

    @Bean(name = AI_CALLS, defaultCandidate = false, destroyMethod = "shutdownNow")
    ExecutorService planAiCalls() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}

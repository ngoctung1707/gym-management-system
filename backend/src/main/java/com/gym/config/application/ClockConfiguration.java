package com.gym.config.application;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Nguồn giờ duy nhất của hệ thống, theo giờ Việt Nam bất kể múi giờ của máy. */
@Configuration(proxyBeanMethods = false)
class ClockConfiguration {

    private static final Clock VIETNAM = Clock.system(ZoneId.of("Asia/Ho_Chi_Minh"));

    @Bean
    @Profile("!demo")
    Clock clock() {
        return VIETNAM;
    }

    @Bean
    @Profile("demo")
    DemoClock demoClock() {
        return new DemoClock(VIETNAM);
    }
}

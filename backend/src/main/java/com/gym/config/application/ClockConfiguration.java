package com.gym.config.application;

import com.gym.config.RealTime;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Nguồn giờ duy nhất của hệ thống, theo giờ Việt Nam bất kể múi giờ của máy. */
@Configuration(proxyBeanMethods = false)
class ClockConfiguration {

    @Bean
    @Profile("!demo")
    Clock clock(RealTime realTime) {
        return realTime.clock();
    }

    @Bean
    @Profile("demo")
    DemoClock demoClock(RealTime realTime) {
        return new DemoClock(realTime.clock());
    }
}

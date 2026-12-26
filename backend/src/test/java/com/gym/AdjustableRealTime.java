package com.gym;

import com.gym.config.RealTime;
import java.time.Duration;
import java.time.Instant;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Giờ thật nhưng chỉnh được, để thử hạn của phiên mà không phải chờ. {@code Clock} nghiệp vụ không đổi theo. */
public class AdjustableRealTime extends RealTime {

    private volatile Duration offset = Duration.ZERO;

    @Override
    public Instant now() {
        return super.now().plus(offset);
    }

    public void advance(Duration duration) {
        offset = offset.plus(duration);
    }

    public void reset() {
        offset = Duration.ZERO;
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class Configuration {

        @Bean
        @Primary
        AdjustableRealTime adjustableRealTime() {
            return new AdjustableRealTime();
        }
    }
}

package com.gym.config.api;

import com.gym.config.application.DemoClock;
import java.time.OffsetDateTime;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("demo")
@RequestMapping("/api/demo/clock")
class DemoClockController {

    private final DemoClock clock;

    DemoClockController(DemoClock clock) {
        this.clock = clock;
    }

    @GetMapping
    DemoClockResponse getDemoClock() {
        return new DemoClockResponse(OffsetDateTime.now(clock), clock.isOverridden());
    }

    @PutMapping
    DemoClockResponse setDemoClock(@RequestBody DemoClockRequest request) {
        clock.set(request.now() == null ? null : request.now().toInstant());
        return getDemoClock();
    }

    record DemoClockRequest(OffsetDateTime now) {
    }

    record DemoClockResponse(OffsetDateTime now, boolean overridden) {
    }
}

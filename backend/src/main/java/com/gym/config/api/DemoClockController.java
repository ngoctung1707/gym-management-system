package com.gym.config.api;

import com.gym.config.EndpointPermission;
import com.gym.config.application.DemoClock;
import jakarta.validation.Valid;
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
    @EndpointPermission("demo:control")
    DemoClockResponse getDemoClock() {
        return new DemoClockResponse(OffsetDateTime.now(clock), clock.isOverridden());
    }

    @PutMapping
    @EndpointPermission("demo:control")
    DemoClockResponse setDemoClock(@Valid @RequestBody DemoClockRequest request) {
        clock.set(request.now() == null ? null : request.now().toInstant());
        return getDemoClock();
    }

    record DemoClockResponse(OffsetDateTime now, boolean overridden) {
    }
}

package com.gym.job.api;

import com.gym.config.EndpointPermission;
import com.gym.job.application.JobRunView;
import com.gym.job.application.JobRunner;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("demo")
class DemoJobController {

    private final JobRunner runner;
    private final Clock clock;

    DemoJobController(JobRunner runner, Clock clock) {
        this.runner = runner;
        this.clock = clock;
    }

    @PostMapping("/api/demo/jobs/{jobName}/run")
    @EndpointPermission("demo:control")
    JobRunResponse runDemoJob(@PathVariable String jobName, @Valid @RequestBody RunJobRequest request) {
        JobRunView run = runner.runOnDemand(jobName, request.businessDate());
        return new JobRunResponse(
                run.jobName(),
                run.businessDate(),
                run.status().name(),
                run.processedCount(),
                run.failedCount(),
                run.finishedAt() == null ? null : run.finishedAt().atZone(clock.getZone()).toOffsetDateTime());
    }

    record JobRunResponse(
            String jobName,
            LocalDate businessDate,
            String status,
            int processedCount,
            int failedCount,
            OffsetDateTime finishedAt) {
    }
}

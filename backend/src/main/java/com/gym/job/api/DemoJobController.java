package com.gym.job.api;

import com.gym.config.BusinessException;
import com.gym.config.EndpointPermission;
import com.gym.config.ErrorCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("demo")
class DemoJobController {

    /** Chưa có tác vụ nào nên mọi tên đều là tên lạ. T0-09 nối {@code JobRunner} vào đây và trả {@code JobRun}. */
    @PostMapping("/api/demo/jobs/{jobName}/run")
    @EndpointPermission("demo:control")
    void runDemoJob(@PathVariable String jobName, @Valid @RequestBody RunJobRequest request) {
        throw new BusinessException(ErrorCode.JOB_UNKNOWN);
    }

    record RunJobRequest(@NotNull(message = "Bắt buộc") LocalDate businessDate) {
    }
}

package com.gym.job.application;

import com.gym.job.domain.JobRun;
import com.gym.job.domain.JobStatus;
import java.time.Instant;
import java.time.LocalDate;

public record JobRunView(
        String jobName,
        LocalDate businessDate,
        JobStatus status,
        int processedCount,
        int failedCount,
        Instant finishedAt) {

    static JobRunView of(JobRun run) {
        return new JobRunView(
                run.jobName(), run.businessDate(), run.status(), run.processedCount(), run.failedCount(),
                run.finishedAt());
    }
}

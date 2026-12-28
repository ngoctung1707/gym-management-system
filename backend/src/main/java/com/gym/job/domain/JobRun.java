package com.gym.job.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.LocalDate;

/** Một tác vụ theo ngày, một ngày nghiệp vụ. Chạy lại thì cập nhật chính dòng này. */
@Entity
public class JobRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String jobName;
    private LocalDate businessDate;

    @Enumerated(EnumType.STRING)
    private JobStatus status;

    private int processedCount;
    private int failedCount;
    private Instant startedAt;
    private Instant finishedAt;

    protected JobRun() {
    }

    public JobRun(JobName jobName, LocalDate businessDate, Instant now) {
        this.jobName = jobName.code();
        this.businessDate = businessDate;
        start(now);
    }

    /** Chạy lần đầu hoặc chạy lại, từ bất kỳ trạng thái nào. */
    public final void start(Instant now) {
        status = JobStatus.RUNNING;
        processedCount = 0;
        failedCount = 0;
        startedAt = now;
        finishedAt = null;
    }

    public void finish(int processed, int failed, Instant now) {
        requireRunning();
        status = failed == 0 ? JobStatus.SUCCEEDED : JobStatus.PARTIAL;
        processedCount = processed;
        failedCount = failed;
        finishedAt = now;
    }

    public void fail(Instant now) {
        requireRunning();
        status = JobStatus.FAILED;
        finishedAt = now;
    }

    private void requireRunning() {
        if (status != JobStatus.RUNNING) {
            throw new IllegalStateException(jobName + " ngày " + businessDate + " đang " + status);
        }
    }

    /** Lần chạy gần nhất kết thúc, hoặc bắt đầu nếu bị ngắt giữa chừng. */
    public Instant lastAttemptAt() {
        return finishedAt == null ? startedAt : finishedAt;
    }

    public String jobName() {
        return jobName;
    }

    public LocalDate businessDate() {
        return businessDate;
    }

    public JobStatus status() {
        return status;
    }

    public int processedCount() {
        return processedCount;
    }

    public int failedCount() {
        return failedCount;
    }

    public Instant finishedAt() {
        return finishedAt;
    }
}

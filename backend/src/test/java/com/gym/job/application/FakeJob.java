package com.gym.job.application;

import com.gym.job.domain.JobName;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** Tác vụ giả: ghi lại các ngày được gọi, kết quả do kiểm thử quyết định. */
public class FakeJob implements ScheduledJob {

    public final List<LocalDate> dates = new CopyOnWriteArrayList<>();
    public volatile Function<LocalDate, JobResult> behavior = date -> JobResult.succeeded(1);

    private final JobName name;

    public FakeJob(JobName name) {
        this.name = name;
    }

    @Override
    public JobName name() {
        return name;
    }

    @Override
    public JobResult run(LocalDate businessDate) {
        dates.add(businessDate);
        return behavior.apply(businessDate);
    }
}

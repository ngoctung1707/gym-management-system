package com.gym.job.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.TraceId;
import com.gym.job.domain.JobName;
import com.gym.job.domain.JobRun;
import com.gym.job.domain.JobRunRepository;
import com.gym.job.domain.JobStatus;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Chạy một tác vụ cho một ngày nghiệp vụ. Tác vụ theo ngày ghi {@code job_run}; tác vụ chạy lặp thì không, vì bảng chỉ
 * có một dòng cho mỗi tác vụ mỗi ngày.
 *
 * <p>Không mở transaction bao quanh tác vụ. Khóa chống chạy chồng nằm trong bộ nhớ: hệ thống chỉ có một backend (01 mục
 * 13), nên dòng {@code RUNNING} không có ai giữ khóa là do backend bị tắt giữa chừng.
 */
@Service
public class JobRunner {

    private static final Logger log = LoggerFactory.getLogger(JobRunner.class);

    private final Map<JobName, ScheduledJob> jobs = new EnumMap<>(JobName.class);
    private final Map<JobName, ReentrantLock> locks = new EnumMap<>(JobName.class);
    private final Set<Execution> inProgress = ConcurrentHashMap.newKeySet();
    private final JobRunRepository runs;
    private final Clock clock;

    @Autowired
    JobRunner(ObjectProvider<ScheduledJob> jobs, JobRunRepository runs, Clock clock) {
        this(jobs.stream().toList(), runs, clock);
    }

    JobRunner(List<ScheduledJob> jobs, JobRunRepository runs, Clock clock) {
        for (ScheduledJob job : jobs) {
            if (this.jobs.put(job.name(), job) != null) {
                throw new IllegalStateException("Hai tác vụ cùng tên " + job.name().code());
            }
            locks.put(job.name(), new ReentrantLock());
        }
        this.runs = runs;
        this.clock = clock;
    }

    /** Các tác vụ đã hiện thực. */
    Set<JobName> available() {
        return Set.copyOf(jobs.keySet());
    }

    /** Chạy tay, kể cả ngày đã chạy. Tác vụ chưa hiện thực coi như không có. */
    public JobRunView runOnDemand(String code, LocalDate businessDate) {
        JobName name = JobName.ofCode(code)
                .filter(jobs::containsKey)
                .orElseThrow(() -> new BusinessException(ErrorCode.JOB_UNKNOWN));
        if (name.isDaily() && !name.daily().runsOn(businessDate)) {
            throw BusinessException.invalidField("businessDate", "Tác vụ này chỉ chạy cho ngày thứ Hai");
        }
        return run(name, businessDate);
    }

    /**
     * Lỗi của tác vụ được ghi vào kết quả, không ném ra. Đúng ngày này đang chạy thì trả {@code RUNNING} ngay; ngày
     * khác của cùng tác vụ đang chạy thì chờ.
     */
    JobRunView run(JobName name, LocalDate businessDate) {
        Execution execution = new Execution(name, businessDate);
        if (!inProgress.add(execution)) {
            return new JobRunView(name.code(), businessDate, JobStatus.RUNNING, 0, 0, null);
        }
        try (TraceId.Scope ignored = TraceId.ensure()) {
            ReentrantLock lock = locks.get(name);
            lock.lock();
            try {
                return JobRunView.of(execute(jobs.get(name), businessDate));
            } finally {
                lock.unlock();
            }
        } finally {
            inProgress.remove(execution);
        }
    }

    private JobRun execute(ScheduledJob job, LocalDate businessDate) {
        JobRun run = save(job, open(job, businessDate));
        String code = job.name().code();
        try {
            JobResult result = job.run(businessDate);
            List<Long> failed = result.failedMemberIds();
            run.finish(result.processedCount(), failed.size(), clock.instant());
            if (!failed.isEmpty()) {
                log.error("Tác vụ {} ngày {} lỗi ở {} hội viên, member.id: {}", code, businessDate, failed.size(), failed);
            } else if (job.name().isDaily()) {
                log.info("Tác vụ {} ngày {} xong, đã xử lý {}", code, businessDate, result.processedCount());
            }
        } catch (RuntimeException e) {
            run.fail(clock.instant());
            log.error("Tác vụ {} ngày {} thất bại", code, businessDate, e);
        }
        return save(job, run);
    }

    private JobRun open(ScheduledJob job, LocalDate businessDate) {
        if (job.name().isDaily()) {
            JobRun existing = runs.findByJobNameAndBusinessDate(job.name().code(), businessDate).orElse(null);
            if (existing != null) {
                existing.start(clock.instant());
                return existing;
            }
        }
        return new JobRun(job.name(), businessDate, clock.instant());
    }

    private JobRun save(ScheduledJob job, JobRun run) {
        return job.name().isDaily() ? runs.save(run) : run;
    }

    private record Execution(JobName name, LocalDate businessDate) {
    }
}

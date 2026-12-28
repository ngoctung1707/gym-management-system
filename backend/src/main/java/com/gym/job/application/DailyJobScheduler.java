package com.gym.job.application;

import com.gym.job.domain.DailySchedule;
import com.gym.job.domain.JobName;
import com.gym.job.domain.JobRun;
import com.gym.job.domain.JobRunRepository;
import com.gym.job.domain.JobStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;

/**
 * Tự chạy và chạy bù tác vụ theo ngày. Mỗi phút xem ngày nào đã đến giờ mà chưa chạy, nên máy tắt hay ngủ qua giờ hẹn
 * đều được bù bằng cùng một cách.
 *
 * <p>Không có ở cấu hình {@code demo}: ở đó Admin tự chạy từng ngày, nếu không thì tua giờ xong hệ thống đã xử lý hết.
 */
@Component
@Profile("!demo")
class DailyJobScheduler {

    static final Duration RETRY_AFTER = Duration.ofMinutes(15);

    private static final Logger log = LoggerFactory.getLogger(DailyJobScheduler.class);
    private static final Duration CHECK_EVERY = Duration.ofMinutes(1);
    private static final Set<JobStatus> UNFINISHED = Set.of(JobStatus.FAILED, JobStatus.RUNNING);

    private final JobRunner runner;
    private final JobRunRepository runs;
    private final Clock clock;
    private final TaskScheduler taskScheduler;

    /** Lần đầu sau khi khởi động: chạy lại ngày bị lỗi ngay, không chờ {@link #RETRY_AFTER}. */
    private boolean firstCheck = true;

    DailyJobScheduler(JobRunner runner, JobRunRepository runs, Clock clock, TaskScheduler taskScheduler) {
        this.runner = runner;
        this.runs = runs;
        this.clock = clock;
        this.taskScheduler = taskScheduler;
    }

    /** Chỉ đặt lịch: chạy bù ở luồng khác để ứng dụng báo sẵn sàng ngay. */
    @EventListener(ApplicationReadyEvent.class)
    void start() {
        taskScheduler.scheduleWithFixedDelay(this::check, CHECK_EVERY);
    }

    private void check() {
        try {
            runDue();
        } catch (RuntimeException e) {
            log.error("Không kiểm tra được tác vụ theo ngày, thử lại sau một phút", e);
        }
    }

    /**
     * Chạy theo đúng thứ tự thời gian của mọi tác vụ. Một ngày chưa xong thì các ngày sau của cùng tác vụ phải chờ, vì
     * kết quả của chúng dựa trên ngày trước.
     */
    synchronized void runDue() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Due> all = new ArrayList<>();
        for (JobName name : runner.available()) {
            if (name.isDaily()) {
                all.addAll(dueOf(name, now));
            }
        }
        all.sort(Comparator.comparing(Due::at));
        Set<JobName> blocked = EnumSet.noneOf(JobName.class);
        for (Due due : all) {
            if (blocked.contains(due.name())) {
                continue;
            }
            boolean tooSoon = !firstCheck && due.lastAttemptAt() != null
                    && clock.instant().isBefore(due.lastAttemptAt().plus(RETRY_AFTER));
            if (tooSoon || !runner.run(due.name(), due.date()).status().isFinished()) {
                blocked.add(due.name());
            }
        }
        firstCheck = false;
    }

    private List<Due> dueOf(JobName name, LocalDateTime now) {
        DailySchedule schedule = name.daily();
        // Bỏ qua ngày tương lai: có thể còn lại từ lúc giả lập giờ trên cùng CSDL.
        LocalDate latest = schedule.latestDue(now);
        LocalDate lastRun = runs
                .findFirstByJobNameAndBusinessDateLessThanEqualOrderByBusinessDateDesc(name.code(), latest)
                .map(JobRun::businessDate)
                .orElse(null);
        Map<LocalDate, JobRun> unfinished = runs
                .findByJobNameAndStatusInAndBusinessDateLessThanEqual(name.code(), UNFINISHED, latest).stream()
                .collect(Collectors.toMap(JobRun::businessDate, Function.identity()));
        return schedule.due(lastRun, unfinished.keySet(), now).stream()
                .map(date -> new Due(name, date, date.atTime(schedule.at()),
                        unfinished.containsKey(date) ? unfinished.get(date).lastAttemptAt() : null))
                .toList();
    }

    /** {@code lastAttemptAt} là {@code null} nếu ngày này chưa chạy lần nào. */
    private record Due(JobName name, LocalDate date, LocalDateTime at, Instant lastAttemptAt) {
    }
}

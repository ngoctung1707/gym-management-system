package com.gym.job.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface JobRunRepository extends Repository<JobRun, Long> {

    JobRun save(JobRun run);

    Optional<JobRun> findByJobNameAndBusinessDate(String jobName, LocalDate businessDate);

    Optional<JobRun> findFirstByJobNameAndBusinessDateLessThanEqualOrderByBusinessDateDesc(
            String jobName, LocalDate until);

    List<JobRun> findByJobNameAndStatusInAndBusinessDateLessThanEqual(
            String jobName, Collection<JobStatus> statuses, LocalDate until);
}

package com.gym.plan.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface WorkoutSessionRepository extends Repository<WorkoutSession, Long> {

    WorkoutSession save(WorkoutSession session);

    void flush();

    boolean existsByPlanIdAndWeekStart(Long planId, LocalDate weekStart);

    List<WorkoutSession> findByMemberIdAndScheduledDateAndStatusIn(
            Long memberId, LocalDate date, Collection<SessionStatus> statuses);

    List<WorkoutSession> findByPlanIdAndStatusAndScheduledDateGreaterThanEqual(
            Long planId, SessionStatus status, LocalDate from);

    @Query("""
            select min(s.scheduledDate) from WorkoutSession s
            where s.planId = :planId and s.scheduledDate >= :from
              and s.status = com.gym.plan.domain.SessionStatus.PLANNED""")
    Optional<LocalDate> findNextDate(Long planId, LocalDate from);

    @Query("select distinct s.weekStart from WorkoutSession s where s.planId = :planId and s.weekStart > :week")
    List<LocalDate> findWeeksAfter(Long planId, LocalDate week);

    /** Xóa cả bài của buổi theo khóa ngoại. Chỉ dùng cho tuần chưa bắt đầu, tức chưa ai tập. */
    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("delete from WorkoutSession s where s.planId = :planId and s.weekStart > :week")
    void deleteWeeksAfter(Long planId, LocalDate week);
}

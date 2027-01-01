package com.gym.plan.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Đổi trạng thái kế hoạch thì phải khóa {@code member} trước (01 mục 9), nên ở đây không khóa dòng nào. */
public interface WorkoutPlanRepository extends Repository<WorkoutPlan, Long> {

    WorkoutPlan save(WorkoutPlan plan);

    void flush();

    /** Chỉ đọc id hội viên, không nạp kế hoạch, nên gọi được trước khi khóa. */
    @Query("select p.memberId from WorkoutPlan p where p.id = :id")
    Optional<Long> findOwnerOf(Long id);

    Optional<WorkoutPlan> findById(Long id);

    Optional<WorkoutPlan> findByIdAndMemberId(Long id, Long memberId);

    /** Mỗi hội viên tối đa một kế hoạch {@code ACTIVE}, một {@code PENDING_REVIEW}. */
    List<WorkoutPlan> findByMemberIdAndStatus(Long memberId, PlanStatus status);

    /** Mới nhất trước. */
    @Query("""
            select p from WorkoutPlan p join fetch p.goal join fetch p.split
            where p.memberId = :memberId and (:status is null or p.status = :status)
            order by p.id desc""")
    List<WorkoutPlan> findOwned(Long memberId, PlanStatus status);

    @Query("""
            select distinct p.memberId from WorkoutPlan p
            where p.status = com.gym.plan.domain.PlanStatus.DRAFT and p.statusChangedAt < :draftSinceBefore
            order by p.memberId""")
    List<Long> findMembersWithDraftBefore(Instant draftSinceBefore);

    /** Gửi trước đứng trước. */
    @Query("""
            select p from WorkoutPlan p join fetch p.goal join fetch p.split
            where p.memberId in :memberIds and p.status = com.gym.plan.domain.PlanStatus.PENDING_REVIEW
            order by p.statusChangedAt, p.id""")
    List<WorkoutPlan> findPendingOf(Collection<Long> memberIds);
}

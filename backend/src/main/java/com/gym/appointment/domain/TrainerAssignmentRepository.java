package com.gym.appointment.domain;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** "Đang phụ trách" là {@code ACTIVE} và chưa qua ngày cuối, giống {@link TrainerAssignment#isEffectiveOn}. */
public interface TrainerAssignmentRepository extends Repository<TrainerAssignment, Long> {

    TrainerAssignment save(TrainerAssignment assignment);

    void flush();

    /** Mỗi hội viên tối đa một ({@code ux_assignment_active}). Gọi sau khi đã khóa {@code member}. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from TrainerAssignment a where a.memberId = :memberId and a.status = " + ACTIVE)
    Optional<TrainerAssignment> lockActive(Long memberId);

    @Query("""
            select a.trainerId from TrainerAssignment a
            where a.memberId = :memberId and a.endDate >= :date and a.status =\s""" + ACTIVE)
    Optional<Long> findTrainerOn(Long memberId, LocalDate date);

    @Query("""
            select a.memberId from TrainerAssignment a
            where a.trainerId = :trainerId and a.endDate >= :date and a.status =\s""" + ACTIVE + " order by a.memberId")
    List<Long> findMembersOn(Long trainerId, LocalDate date);

    @Query("select count(a) from TrainerAssignment a where a.trainerId = :trainerId and a.endDate >= :date and a.status = "
            + ACTIVE)
    int countMembersOn(Long trainerId, LocalDate date);

    @Query("""
            select a.trainerId as trainerId, count(a) as members from TrainerAssignment a
            where a.endDate >= :date and a.status =\s""" + ACTIVE + " group by a.trainerId")
    List<TrainerLoad> countMembersByTrainer(LocalDate date);

    /** Phân công gần nhất của từng hội viên, kể cả đã kết thúc. */
    @Query("""
            select a from TrainerAssignment a
            where a.id in (select max(b.id) from TrainerAssignment b where b.memberId in :memberIds group by b.memberId)""")
    List<TrainerAssignment> findLatest(Collection<Long> memberIds);

    @Query("select a.memberId from TrainerAssignment a where a.endDate < :date and a.status = " + ACTIVE
            + " order by a.memberId")
    List<Long> findMembersOverdue(LocalDate date);

    interface TrainerLoad {

        Long getTrainerId();

        long getMembers();
    }

    String ACTIVE = "com.gym.appointment.domain.AssignmentStatus.ACTIVE";
}

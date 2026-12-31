package com.gym.plan.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface PlanGenerationRepository extends Repository<PlanGeneration, Long> {

    PlanGeneration save(PlanGeneration generation);

    Optional<PlanGeneration> findById(Long id);

    Optional<PlanGeneration> findByIdAndMemberId(Long id, Long memberId);

    /** Yêu cầu chưa xong của hội viên, tối đa một theo {@code ux_plan_generation_running}. */
    @Query("""
            select g from PlanGeneration g
            where g.memberId = :memberId and g.type = :type and g.status in""" + " " + OPEN)
    Optional<PlanGeneration> findOpen(Long memberId, GenerationType type);

    @Query("select g from PlanGeneration g where g.status in " + OPEN)
    List<PlanGeneration> findAllOpen();

    /** Không tính lần hỏng do hệ thống: đó không phải lỗi của hội viên. */
    @Query("""
            select count(g) from PlanGeneration g
            where g.memberId = :memberId and g.type = :type and g.createdAt >= :from and g.createdAt < :to
              and (g.errorCode is null or g.errorCode <> 'INTERNAL_ERROR')""")
    long countRequests(Long memberId, GenerationType type, Instant from, Instant to);

    String OPEN = "(com.gym.plan.domain.GenerationStatus.QUEUED, com.gym.plan.domain.GenerationStatus.RUNNING)";
}

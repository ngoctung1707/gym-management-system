package com.gym.appointment.domain;

import com.gym.config.ErrorCode;
import com.gym.config.IllegalStateTransitionException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.LocalDate;

/** Một huấn luyện viên phụ trách một hội viên trong thời hạn của một gói. */
@Entity
public class TrainerAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long memberId;
    private Long trainerId;
    private Long membershipId;

    @Enumerated(EnumType.STRING)
    private AssignmentStatus status;

    private LocalDate startDate;
    private LocalDate endDate;
    private Long assignedById;

    @Column(updatable = false)
    private Instant createdAt;

    protected TrainerAssignment() {
    }

    /** @param endDate ngày cuối của gói */
    public static TrainerAssignment start(
            Long memberId,
            Long trainerId,
            Long membershipId,
            LocalDate startDate,
            LocalDate endDate,
            Long assignedById,
            Instant now) {
        TrainerAssignment assignment = new TrainerAssignment();
        assignment.memberId = memberId;
        assignment.trainerId = trainerId;
        assignment.membershipId = membershipId;
        assignment.status = AssignmentStatus.ACTIVE;
        assignment.startDate = startDate;
        assignment.endDate = endDate;
        assignment.assignedById = assignedById;
        assignment.createdAt = now;
        return assignment;
    }

    /** Đổi người phụ trách, hoặc gói đã hết hạn. Ngày cuối luôn nằm trong khoảng đã phân công. */
    public void end(LocalDate date) {
        if (status != AssignmentStatus.ACTIVE) {
            throw new IllegalStateTransitionException(ErrorCode.NO_ACTIVE_TRAINER);
        }
        status = AssignmentStatus.ENDED;
        if (date.isBefore(endDate)) {
            endDate = date.isBefore(startDate) ? startDate : date;
        }
    }

    /** Phân công {@code ACTIVE} đã qua ngày cuối thì không còn hiệu lực, dù tác vụ chuyển ngày chưa chạy tới. */
    public boolean isEffectiveOn(LocalDate date) {
        return status == AssignmentStatus.ACTIVE && !endDate.isBefore(date);
    }

    public Long id() {
        return id;
    }

    public Long memberId() {
        return memberId;
    }

    public Long trainerId() {
        return trainerId;
    }

    public Long membershipId() {
        return membershipId;
    }

    public AssignmentStatus status() {
        return status;
    }

    public LocalDate startDate() {
        return startDate;
    }

    public LocalDate endDate() {
        return endDate;
    }
}

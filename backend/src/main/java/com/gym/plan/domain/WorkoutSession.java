package com.gym.plan.domain;

import com.gym.config.ErrorCode;
import com.gym.config.IllegalStateTransitionException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;

/**
 * Buổi thật của một ngày. Ghi hiệp, đổi bài làm ở T1-11; chốt chuyên cần ở T1-12; gắn lịch PT ở T2-01.
 */
@Entity
public class WorkoutSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private Long memberId;

    @Column(updatable = false)
    private Long planId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_session_id", updatable = false)
    private WorkoutPlanSession planSession;

    @Column(updatable = false)
    private LocalDate weekStart;

    /** Ngày theo buổi mẫu. Buổi thay thế mang ngày gốc của buổi bị lỡ, không phải ngày đã lùi. */
    @Column(updatable = false)
    private LocalDate originalDate;

    private LocalDate scheduledDate;

    @Enumerated(EnumType.STRING)
    private SessionStatus status;

    @Enumerated(EnumType.STRING)
    private SessionStatusReason statusReason;

    @Enumerated(EnumType.STRING)
    private SessionType sessionType;

    /** Buổi bị lỡ mà buổi này thay thế. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rescheduled_from_id", updatable = false)
    private WorkoutSession rescheduledFrom;

    @OneToMany(mappedBy = "session", cascade = CascadeType.PERSIST)
    @BatchSize(size = 50)
    private List<WorkoutSessionExercise> exercises = new ArrayList<>();

    protected WorkoutSession() {
    }

    /** @param generated kết quả của {@link WeekScheduleGenerator} cho buổi mẫu này */
    public WorkoutSession(
            WorkoutPlan plan,
            WorkoutPlanSession planSession,
            LocalDate weekStart,
            WeekSession generated,
            WorkoutSession rescheduledFrom) {
        this.memberId = plan.memberId();
        this.planId = plan.id();
        this.planSession = planSession;
        this.weekStart = weekStart;
        this.originalDate = planSession.dateIn(weekStart);
        this.scheduledDate = generated.date();
        this.status = generated.status();
        this.statusReason = generated.reason();
        this.sessionType = generated.type();
        this.rescheduledFrom = rescheduledFrom;
        for (WorkoutPlanExercise exercise : planSession.exercises()) {
            exercises.add(new WorkoutSessionExercise(this, exercise));
        }
    }

    /** Bỏ buổi vì lý do không do hội viên, nên không tính là lỡ. */
    public void skip(SessionStatusReason reason) {
        if (status != SessionStatus.PLANNED) {
            throw new IllegalStateTransitionException(ErrorCode.SESSION_NOT_PLANNED);
        }
        status = SessionStatus.SKIPPED;
        statusReason = reason;
    }

    public Long id() {
        return id;
    }

    public WorkoutPlanSession planSession() {
        return planSession;
    }

    public LocalDate originalDate() {
        return originalDate;
    }

    public LocalDate scheduledDate() {
        return scheduledDate;
    }

    public SessionStatus status() {
        return status;
    }

    public SessionStatusReason statusReason() {
        return statusReason;
    }
}

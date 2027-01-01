package com.gym.plan.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Một bài trong buổi mẫu, kèm số hiệp và mức cần đạt. */
@Entity
public class WorkoutPlanExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_session_id", updatable = false)
    private WorkoutPlanSession planSession;

    private Long exerciseId;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int orderInSession;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int sets;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer repMin;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer repMax;

    private Integer durationSeconds;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int restSeconds;

    /** PT giữ bài chống chỉ định hoặc vượt mức va đập thì phải ghi lý do (BR-16, 28). */
    private String overrideReason;

    protected WorkoutPlanExercise() {
    }

    WorkoutPlanExercise(
            WorkoutPlanSession planSession, int orderInSession, SelectedExercise item, String overrideReason) {
        this.planSession = planSession;
        this.exerciseId = item.exerciseId();
        this.orderInSession = orderInSession;
        this.sets = item.sets();
        this.repMin = item.repMin();
        this.repMax = item.repMax();
        this.durationSeconds = item.durationSeconds();
        this.restSeconds = item.restSeconds();
        this.overrideReason = overrideReason;
    }

    public Long id() {
        return id;
    }

    public Long exerciseId() {
        return exerciseId;
    }

    public int orderInSession() {
        return orderInSession;
    }

    public SelectedExercise target() {
        return new SelectedExercise(exerciseId, sets, repMin, repMax, durationSeconds, restSeconds);
    }

    public String overrideReason() {
        return overrideReason;
    }
}

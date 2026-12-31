package com.gym.plan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Bài của một buổi thật. Lúc sinh lịch thì giống buổi mẫu; đổi bài làm ở T1-11. */
@Entity
public class WorkoutSessionExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", updatable = false)
    private WorkoutSession session;

    @Column(updatable = false)
    private Long planExerciseId;

    /** Bài thực tế sẽ tập. */
    private Long exerciseId;

    protected WorkoutSessionExercise() {
    }

    WorkoutSessionExercise(WorkoutSession session, WorkoutPlanExercise planned) {
        this.session = session;
        this.planExerciseId = planned.id();
        this.exerciseId = planned.exerciseId();
    }
}

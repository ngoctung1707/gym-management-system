package com.gym.plan.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Buổi mẫu trong tuần của kế hoạch. Buổi thật của từng ngày là {@link WorkoutSession}. */
@Entity
public class WorkoutPlanSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", updatable = false)
    private WorkoutPlan plan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_id", updatable = false)
    private SplitSessionTemplate template;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int sessionOrder;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int dayOfWeek;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int estimatedMinutes;

    @OneToMany(mappedBy = "planSession", cascade = CascadeType.PERSIST, orphanRemoval = true)
    @OrderBy("orderInSession")
    @BatchSize(size = 50)
    private List<WorkoutPlanExercise> exercises = new ArrayList<>();

    protected WorkoutPlanSession() {
    }

    WorkoutPlanSession(
            WorkoutPlan plan,
            SplitSessionTemplate template,
            int sessionOrder,
            int dayOfWeek,
            int estimatedMinutes,
            List<SelectedExercise> selected) {
        this.plan = plan;
        this.template = template;
        this.sessionOrder = sessionOrder;
        this.dayOfWeek = dayOfWeek;
        this.estimatedMinutes = estimatedMinutes;
        for (SelectedExercise item : selected) {
            exercises.add(new WorkoutPlanExercise(this, exercises.size() + 1, item, null));
        }
    }

    void clearExercises() {
        exercises.clear();
    }

    void edit(EditedSession edited, int newEstimatedMinutes) {
        dayOfWeek = edited.dayOfWeek();
        estimatedMinutes = newEstimatedMinutes;
        for (EditedExercise item : edited.exercises()) {
            exercises.add(new WorkoutPlanExercise(this, exercises.size() + 1, item.target(), item.overrideReason()));
        }
    }

    void moveTo(int newDayOfWeek) {
        dayOfWeek = newDayOfWeek;
    }

    /** @param weekStart thứ Hai của tuần */
    public LocalDate dateIn(LocalDate weekStart) {
        return weekStart.plusDays(dayOfWeek - 1L);
    }

    public Long id() {
        return id;
    }

    public SplitSessionTemplate template() {
        return template;
    }

    public int sessionOrder() {
        return sessionOrder;
    }

    /** 1 = thứ Hai … 7 = Chủ nhật. */
    public int dayOfWeek() {
        return dayOfWeek;
    }

    public int estimatedMinutes() {
        return estimatedMinutes;
    }

    /** Theo thứ tự tập. */
    public List<WorkoutPlanExercise> exercises() {
        return List.copyOf(exercises);
    }
}

package com.gym.plan.domain;

import com.gym.exercise.ExerciseCategory;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.util.Set;
import org.hibernate.annotations.BatchSize;

/** Một buổi trong kiểu lịch, ở đây chỉ đọc. */
@Entity
public class SplitSessionTemplate {

    @Id
    private Long id;

    private short cycleOrder;
    private String code;
    private String name;

    @Enumerated(EnumType.STRING)
    private ExerciseCategory category;

    @ElementCollection
    @CollectionTable(name = "split_template_muscle_group", joinColumns = @JoinColumn(name = "template_id"))
    @Column(name = "muscle_group_id")
    @BatchSize(size = 50)
    private Set<Long> muscleGroupIds;

    protected SplitSessionTemplate() {
    }

    public Long id() {
        return id;
    }

    public String code() {
        return code;
    }

    public String name() {
        return name;
    }

    public ExerciseCategory category() {
        return category;
    }

    public Set<Long> muscleGroupIds() {
        return Set.copyOf(muscleGroupIds);
    }
}

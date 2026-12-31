package com.gym.plan.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import java.util.Map;
import org.hibernate.annotations.BatchSize;

/** Mục tiêu tập trong danh mục, ở đây chỉ đọc. Các cột về dinh dưỡng do T2-07 bổ sung. */
@Entity
public class TrainingGoal {

    @Id
    private Long id;

    private String code;
    private String name;
    private String description;
    private boolean requiresTrainer;

    @Column(name = "is_active")
    private boolean active;

    private short sortOrder;

    /** Thứ tự ưu tiên theo mã số kiểu lịch, 1 là ưu tiên nhất. */
    @ElementCollection
    @CollectionTable(name = "goal_split", joinColumns = @JoinColumn(name = "goal_id"))
    @MapKeyColumn(name = "split_id")
    @Column(name = "priority")
    @BatchSize(size = 50)
    private Map<Long, Short> splitPriorities;

    protected TrainingGoal() {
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

    public String description() {
        return description;
    }

    public boolean requiresTrainer() {
        return requiresTrainer;
    }

    public boolean isActive() {
        return active;
    }

    public Map<Long, Short> splitPriorities() {
        return Map.copyOf(splitPriorities);
    }
}

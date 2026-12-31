package com.gym.plan.domain;

import com.gym.exercise.Level;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.BatchSize;

/** Kiểu lịch trong danh mục, ở đây chỉ đọc. */
@Entity
public class WorkoutSplit {

    @Id
    private Long id;

    private String code;
    private String name;
    private String description;
    private Integer[] allowedSessionCounts;

    @Enumerated(EnumType.STRING)
    private Level minLevel;

    @Enumerated(EnumType.STRING)
    private Level maxLevel;

    @Column(name = "is_active")
    private boolean active;

    @OneToMany
    @JoinColumn(name = "split_id")
    @OrderBy("cycleOrder")
    @BatchSize(size = 50)
    private List<SplitSessionTemplate> templates;

    protected WorkoutSplit() {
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

    public Set<Integer> allowedSessionCounts() {
        return Set.of(allowedSessionCounts);
    }

    public Level minLevel() {
        return minLevel;
    }

    public Level maxLevel() {
        return maxLevel;
    }

    /** Theo {@code cycleOrder}. */
    public List<SplitSessionTemplate> templates() {
        return List.copyOf(templates);
    }

    /** Buổi mẫu của buổi thứ {@code order} (từ 1), lấy vòng như {@link SplitCatalog.Split#sequence}. */
    public SplitSessionTemplate templateOf(int order) {
        return templates.get((order - 1) % templates.size());
    }
}

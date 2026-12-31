package com.gym.plan.domain;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.Level;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Hồ sơ tập của một hội viên. */
@Entity
public class TrainingProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private Long memberId;

    private Long goalId;

    @Enumerated(EnumType.STRING)
    private Level level;

    private Integer[] availableDays;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int maxSessionMinutes;

    private String[] injuredRegions;

    private String note;
    private Instant updatedAt;

    @ElementCollection
    @CollectionTable(name = "training_profile_focus_muscle", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "muscle_group_id")
    private Set<Long> focusMuscleGroupIds = new HashSet<>();

    protected TrainingProfile() {
    }

    public TrainingProfile(long memberId, TrainingPreferences preferences, Instant now) {
        this.memberId = memberId;
        update(preferences, now);
    }

    public void update(TrainingPreferences preferences, Instant now) {
        goalId = preferences.goalId();
        level = preferences.level();
        availableDays = Days.toColumn(preferences.availableDays());
        maxSessionMinutes = preferences.maxSessionMinutes();
        injuredRegions = preferences.injuredRegions().stream().sorted().map(Enum::name).toArray(String[]::new);
        note = preferences.note();
        // Sửa ngay trên tập đang có, để chỉ ghi phần khác.
        focusMuscleGroupIds.retainAll(preferences.focusMuscleGroupIds());
        focusMuscleGroupIds.addAll(preferences.focusMuscleGroupIds());
        updatedAt = now;
    }

    public TrainingPreferences preferences() {
        return new TrainingPreferences(goalId, level, Days.fromColumn(availableDays), maxSessionMinutes,
                Arrays.stream(injuredRegions).map(BodyRegion::valueOf).collect(Collectors.toSet()),
                focusMuscleGroupIds, note);
    }

    public Long memberId() {
        return memberId;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}

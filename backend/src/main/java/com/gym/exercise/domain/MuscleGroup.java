package com.gym.exercise.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Danh mục nạp sẵn, chỉ đọc. */
@Entity
public class MuscleGroup {

    @Id
    private Long id;

    private String code;
    private String name;
    private short sortOrder;

    protected MuscleGroup() {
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
}

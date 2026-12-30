package com.gym.exercise.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;

/** Thiết bị của phòng gym. Gỡ khỏi danh mục là xóa mềm, bài đã gắn vẫn giữ tên thiết bị (BR-19). */
@Entity
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;
    private String imagePath;
    private Instant deletedAt;

    protected Equipment() {
    }

    public Long id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public String imagePath() {
        return imagePath;
    }

    public boolean isListed() {
        return deletedAt == null;
    }
}

package com.gym.config.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class SystemSetting {

    @Id
    private String key;

    private String value;

    protected SystemSetting() {
    }

    public String value() {
        return value;
    }
}

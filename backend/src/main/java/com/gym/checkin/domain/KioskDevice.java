package com.gym.checkin.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Mới ánh xạ các cột cần để kiểm tra khóa. T1-05 bổ sung phần quản lý thiết bị. */
@Entity
public class KioskDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String apiKeyHash;

    @Column(name = "is_active")
    private boolean active;

    protected KioskDevice() {
    }

    public Long id() {
        return id;
    }
}

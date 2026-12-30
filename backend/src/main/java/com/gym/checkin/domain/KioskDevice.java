package com.gym.checkin.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Duration;
import java.time.Instant;

/** Máy đặt ở quầy. Mất khóa thì tạo thiết bị mới: hệ thống chỉ giữ bản băm. */
@Entity
public class KioskDevice {

    /** Kiosk gọi liên tục; ghi thưa để không ghi CSDL ở mỗi yêu cầu. */
    private static final Duration SEEN_PRECISION = Duration.ofMinutes(1);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(updatable = false)
    private String apiKeyHash;

    @Column(name = "is_active")
    private boolean active;

    /** Chỉ ghi qua {@link KioskDeviceRepository#markSeen}, để Admin sửa thiết bị không ghi đè giá trị mới hơn. */
    @Column(insertable = false, updatable = false)
    private Instant lastSeenAt;

    protected KioskDevice() {
    }

    public KioskDevice(String name, String apiKeyHash) {
        this.name = name;
        this.apiKeyHash = apiKeyHash;
        this.active = true;
    }

    public void rename(String newName) {
        name = newName;
    }

    public void activate() {
        active = true;
    }

    public void deactivate() {
        active = false;
    }

    /** Giá trị cũ ở tương lai là do giờ giả lập vừa lùi lại: cũng phải ghi mới. */
    public boolean needsSeenUpdate(Instant now) {
        return lastSeenAt == null
                || lastSeenAt.isAfter(now)
                || !lastSeenAt.plus(SEEN_PRECISION).isAfter(now);
    }

    public Long id() {
        return id;
    }

    public String name() {
        return name;
    }

    public boolean isActive() {
        return active;
    }

    public Instant lastSeenAt() {
        return lastSeenAt;
    }
}

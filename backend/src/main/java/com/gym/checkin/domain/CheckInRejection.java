package com.gym.checkin.domain;

import com.gym.checkin.CheckInMethod;
import com.gym.checkin.RejectionReason;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;

@Entity
public class CheckInRejection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@code null} khi không biết là ai. */
    private Long memberId;

    private Long kioskDeviceId;

    @Enumerated(EnumType.STRING)
    private CheckInMethod method;

    @Enumerated(EnumType.STRING)
    private RejectionReason reasonCode;

    private Instant occurredAt;

    protected CheckInRejection() {
    }

    public CheckInRejection(
            Long memberId, Long kioskDeviceId, CheckInMethod method, RejectionReason reasonCode, Instant now) {
        this.memberId = memberId;
        this.kioskDeviceId = kioskDeviceId;
        this.method = method;
        this.reasonCode = reasonCode;
        this.occurredAt = now;
    }
}

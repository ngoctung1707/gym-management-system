package com.gym.checkin.domain;

import com.gym.checkin.CheckInMethod;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.LocalDate;

/** Một lượt vào phòng tập. Chưa ánh xạ người ghi và lý do của lượt thủ công: T3-03 bổ sung. */
@Entity
public class CheckIn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long memberId;
    private Long membershipId;

    @Enumerated(EnumType.STRING)
    private CheckInMethod method;

    private Instant checkedInAt;

    /** Ngày theo giờ Việt Nam. */
    private LocalDate businessDate;

    private Long kioskDeviceId;

    /** Chỉ có khi check-in bằng khuôn mặt. */
    private Float similarity;

    protected CheckIn() {
    }

    public static CheckIn atKiosk(
            long memberId,
            long membershipId,
            CheckInMethod method,
            long kioskDeviceId,
            Double similarity,
            Instant now,
            LocalDate today) {
        CheckIn checkIn = new CheckIn();
        checkIn.memberId = memberId;
        checkIn.membershipId = membershipId;
        checkIn.method = method;
        checkIn.kioskDeviceId = kioskDeviceId;
        checkIn.similarity = similarity == null ? null : similarity.floatValue();
        checkIn.checkedInAt = now;
        checkIn.businessDate = today;
        return checkIn;
    }

    public Long id() {
        return id;
    }

    public Instant checkedInAt() {
        return checkedInAt;
    }
}

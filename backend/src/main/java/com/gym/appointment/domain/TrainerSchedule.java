package com.gym.appointment.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Khung giờ của huấn luyện viên. Mới ánh xạ phần cần để gợi ý; T2-01 bổ sung khi làm màn khai khung giờ. */
@Entity
public class TrainerSchedule {

    @Id
    private Long id;

    private Long trainerId;

    /** 1 là thứ Hai, 7 là Chủ nhật; {@code null} với ngoại lệ theo ngày. */
    private Short dayOfWeek;

    private boolean isAvailable;

    protected TrainerSchedule() {
    }
}

package com.gym.appointment.domain;

/** {@code SCHEDULED} có trong thiết kế nhưng không dùng: chỉ phân công cho gói đang hiệu lực (07, UC-ADM-03). */
public enum AssignmentStatus {
    SCHEDULED,
    ACTIVE,
    ENDED
}

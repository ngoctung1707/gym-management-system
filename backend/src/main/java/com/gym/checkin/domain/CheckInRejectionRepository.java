package com.gym.checkin.domain;

import org.springframework.data.repository.Repository;

public interface CheckInRejectionRepository extends Repository<CheckInRejection, Long> {

    CheckInRejection save(CheckInRejection rejection);
}

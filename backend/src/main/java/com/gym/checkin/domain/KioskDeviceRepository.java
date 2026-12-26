package com.gym.checkin.domain;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface KioskDeviceRepository extends Repository<KioskDevice, Long> {

    Optional<KioskDevice> findByApiKeyHashAndActiveTrue(String apiKeyHash);
}

package com.gym.checkin.domain;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface KioskDeviceRepository extends Repository<KioskDevice, Long> {

    KioskDevice save(KioskDevice device);

    Optional<KioskDevice> findById(Long id);

    List<KioskDevice> findAllByOrderById();

    Optional<KioskDevice> findByApiKeyHashAndActiveTrue(String apiKeyHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from KioskDevice d where d.id = :id")
    Optional<KioskDevice> lockById(Long id);

    @Modifying
    @Query("update KioskDevice d set d.lastSeenAt = :now where d.id = :id")
    void markSeen(Long id, Instant now);
}

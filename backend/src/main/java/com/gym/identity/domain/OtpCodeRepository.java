package com.gym.identity.domain;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface OtpCodeRepository extends Repository<OtpCode, Long> {

    OtpCode save(OtpCode code);

    Optional<OtpCode> findFirstByEmailAndPurposeOrderByIdDesc(String email, OtpPurpose purpose);

    @Query("select count(c) from OtpCode c where c.email = :email and c.createdAt > :since")
    long countSince(String email, Instant since);

    @Modifying(flushAutomatically = true)
    @Query("""
            update OtpCode c set c.consumedAt = :now
            where c.email = :email and c.purpose = :purpose and c.consumedAt is null""")
    void cancelAll(String email, OtpPurpose purpose, Instant now);

    @Modifying(flushAutomatically = true)
    @Query("update OtpCode c set c.consumedAt = :now where c.id = :id and c.consumedAt is null")
    void cancel(Long id, Instant now);
}

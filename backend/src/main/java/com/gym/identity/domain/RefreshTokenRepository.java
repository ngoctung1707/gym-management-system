package com.gym.identity.domain;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface RefreshTokenRepository extends Repository<RefreshToken, Long> {

    RefreshToken save(RefreshToken token);

    @Query("select t.userId from RefreshToken t where t.tokenHash = :tokenHash")
    Optional<Long> findUserIdByTokenHash(String tokenHash);

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Query("""
            select count(t) > 0 from RefreshToken t
            where t.familyId = :familyId and t.userId = :userId and t.revokedAt is null and t.expiresAt > :now""")
    boolean isFamilyActive(UUID familyId, Long userId, Instant now);

    @Modifying(flushAutomatically = true)
    @Query("update RefreshToken t set t.revokedAt = :now where t.familyId = :familyId and t.revokedAt is null")
    void revokeFamily(UUID familyId, Instant now);

    @Modifying(flushAutomatically = true)
    @Query("update RefreshToken t set t.revokedAt = :now where t.userId = :userId and t.revokedAt is null")
    void revokeAll(Long userId, Instant now);

    @Modifying(flushAutomatically = true)
    @Query("""
            update RefreshToken t set t.revokedAt = :now
            where t.userId = :userId and t.familyId <> :keptFamilyId and t.revokedAt is null""")
    void revokeOtherFamilies(Long userId, UUID keptFamilyId, Instant now);

    /** Token đã xoay vòng của chuỗi hết hạn ngay, không còn được dùng lại trong {@link RefreshToken#REUSE_GRACE}. */
    @Modifying(flushAutomatically = true)
    @Query("""
            update RefreshToken t set t.expiresAt = :now
            where t.familyId = :familyId and t.revokedAt is not null and t.expiresAt > :now""")
    void endReuseGrace(UUID familyId, Instant now);
}

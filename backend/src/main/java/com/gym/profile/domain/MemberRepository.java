package com.gym.profile.domain;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface MemberRepository extends Repository<Member, Long> {

    Member save(Member member);

    Optional<Member> findById(Long id);

    Optional<Member> findByUserId(Long userId);

    @Query("select m from Member m where m.id in :ids")
    List<Member> findAllByIds(Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.id = :id")
    Optional<Member> lockById(Long id);

    @Query(value = "SELECT nextval('member_code_seq')", nativeQuery = true)
    long nextCodeNumber();

    @Modifying(flushAutomatically = true)
    @Query("delete from Member m where m.userId in :userIds")
    void deleteByUserIds(Collection<Long> userIds);
}

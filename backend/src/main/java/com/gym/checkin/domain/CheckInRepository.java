package com.gym.checkin.domain;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface CheckInRepository extends Repository<CheckIn, Long> {

    CheckIn save(CheckIn checkIn);

    /** Lượt trong khoảng {@code (after, until]}, mới nhất đứng trước. Gọi sau khi đã khóa {@code member}. */
    @Query("""
            select c from CheckIn c
            where c.memberId = :memberId and c.checkedInAt > :after and c.checkedInAt <= :until
            order by c.checkedInAt desc""")
    List<CheckIn> findWithin(Long memberId, Instant after, Instant until, Limit limit);
}

package com.gym.profile.domain;

import java.util.List;
import org.springframework.data.repository.Repository;

public interface ConsentRecordRepository extends Repository<ConsentRecord, Long> {

    ConsentRecord save(ConsentRecord consent);

    List<ConsentRecord> findByMemberIdAndTypeAndRevokedAtIsNull(Long memberId, ConsentType type);
}

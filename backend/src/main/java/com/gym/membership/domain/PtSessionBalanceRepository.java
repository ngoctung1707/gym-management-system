package com.gym.membership.domain;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface PtSessionBalanceRepository extends Repository<PtSessionBalance, Long> {

    PtSessionBalance save(PtSessionBalance balance);

    Optional<PtSessionBalance> findByMembershipId(Long membershipId);

    boolean existsByMembershipId(Long membershipId);
}

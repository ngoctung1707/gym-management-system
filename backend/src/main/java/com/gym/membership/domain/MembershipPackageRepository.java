package com.gym.membership.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface MembershipPackageRepository extends Repository<MembershipPackage, Long> {

    MembershipPackage save(MembershipPackage membershipPackage);

    Optional<MembershipPackage> findById(Long id);

    /** Gói ngắn trước, cùng thời hạn thì gói rẻ trước. */
    @Query("select p from MembershipPackage p order by p.durationDays, p.price, p.id")
    List<MembershipPackage> findAllInOrder();
}

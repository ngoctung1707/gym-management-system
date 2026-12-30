package com.gym.membership.domain;

import com.gym.membership.MembershipStatus;
import com.gym.membership.TrainerMembership;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface MembershipRepository extends Repository<Membership, Long> {

    Membership save(Membership membership);

    void flush();

    Optional<Membership> findById(Long id);

    /** Chỉ đọc id, không nạp entity: phải khóa {@code member} rồi mới được đọc gói để xét trạng thái. */
    @Query("select m.memberId from Membership m where m.id = :id")
    Optional<Long> findMemberId(Long id);

    /** Các gói chưa kết thúc của hội viên, mỗi trạng thái tối đa một (BR-43). Gọi sau khi đã khóa {@code member}. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Membership m where m.memberId = :memberId and m.status in " + OPEN + " order by m.id")
    List<Membership> lockOpen(Long memberId);

    @Query("""
            select m from Membership m join fetch m.membershipPackage
            where m.memberId = :memberId and m.status in\s""" + OPEN)
    List<Membership> findOpen(Long memberId);

    boolean existsByMemberIdAndStatus(Long memberId, MembershipStatus status);

    /** Gọi sau khi đã khóa {@code member}. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Membership m where m.id = :id and m.memberId = :memberId")
    Optional<Membership> lockOwned(Long id, Long memberId);

    @Query("""
            select distinct m.memberId from Membership m
            where (m.status = com.gym.membership.MembershipStatus.ACTIVE and m.endDate < :date)
               or (m.status = com.gym.membership.MembershipStatus.UPCOMING and m.startDate <= :date)
            order by m.memberId""")
    List<Long> findMembersToRollOver(LocalDate date);

    @Query("""
            select m.memberId from Membership m
            where m.status = com.gym.membership.MembershipStatus.PENDING_PAYMENT and m.paymentDeadline <= :now
            order by m.memberId""")
    List<Long> findMembersWithOverduePayment(Instant now);

    @Query("""
            select new com.gym.membership.TrainerMembership(
                m.id, m.memberId, m.membershipPackage.name, m.startDate, m.preferredTrainerId)
            from Membership m
            where (m.status = com.gym.membership.MembershipStatus.ACTIVE
                   or m.status = com.gym.membership.MembershipStatus.UPCOMING and m.startDate <= :date)
              and m.endDate >= :date
              and exists (select 1 from PtSessionBalance b where b.membershipId = m.id)
            order by m.startDate, m.id""")
    List<TrainerMembership> findWithTrainerOn(LocalDate date);

    /** Số hội viên đang dùng từng gói; gói không có ai thì không có dòng. */
    @Query("""
            select m.membershipPackage.id as packageId, count(m) as members from Membership m
            where m.status in (com.gym.membership.MembershipStatus.ACTIVE,
                               com.gym.membership.MembershipStatus.PAUSED)
            group by m.membershipPackage.id""")
    List<PackageUsage> countCurrentByPackage();

    interface PackageUsage {

        Long getPackageId();

        long getMembers();
    }

    String OPEN = """
            (com.gym.membership.MembershipStatus.PENDING_PAYMENT,
             com.gym.membership.MembershipStatus.UPCOMING,
             com.gym.membership.MembershipStatus.ACTIVE,
             com.gym.membership.MembershipStatus.PAUSED)""";
}

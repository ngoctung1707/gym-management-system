package com.gym.payment.domain;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface PaymentRepository extends Repository<Payment, Long> {

    Payment save(Payment payment);

    Optional<Payment> findByTransactionRef(String transactionRef);

    /** Khóa giao dịch trước, rồi mới tới {@code member}, {@code membership} (01 mục 9). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.transactionRef = :transactionRef")
    Optional<Payment> lockByTransactionRef(String transactionRef);

    /** Giao dịch chưa có kết quả, đã tạo từ trước {@code createdBefore} hoặc link đã hết hạn. Mốc giờ thật. */
    @Query("""
            select p.transactionRef from Payment p
            where p.status = com.gym.payment.domain.PaymentStatus.PENDING
              and (p.gatewayCreatedAt <= :createdBefore or p.expiresAt <= :now)
            order by p.id""")
    List<String> findUnsettled(Instant createdBefore, Instant now);
}

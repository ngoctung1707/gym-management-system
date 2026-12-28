package com.gym.payment.application;

import com.gym.membership.MembershipInfo;
import com.gym.payment.domain.Payment;
import com.gym.payment.domain.PaymentMethod;
import com.gym.payment.domain.PaymentStatus;
import java.time.Instant;

/** Giao dịch kèm gói được mua. */
public record PaymentView(
        long id,
        String transactionRef,
        PaymentMethod method,
        PaymentStatus status,
        long amount,
        boolean refundRequired,
        Instant paidAt,
        Instant createdAt,
        MembershipInfo membership) {

    static PaymentView of(Payment payment, MembershipInfo membership) {
        return new PaymentView(
                payment.id(),
                payment.transactionRef(),
                payment.method(),
                payment.status(),
                payment.amount(),
                payment.refundRequired(),
                payment.paidAt(),
                payment.createdAt(),
                membership);
    }
}

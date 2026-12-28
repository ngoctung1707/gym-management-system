package com.gym.payment.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gym.membership.MembershipInfo;
import com.gym.membership.MembershipStatus;
import com.gym.payment.application.PaymentView;
import com.gym.payment.domain.PaymentMethod;
import com.gym.payment.domain.PaymentStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Schema {@code PaymentDetail}. Chưa có khuyến mãi nên giá gốc là giá của gói và không có phần giảm. */
record PaymentDetailResponse(
        long id,
        String transactionRef,
        PaymentMethod method,
        PaymentStatus status,
        long amount,
        long originalAmount,
        long discountAmount,
        boolean refundRequired,
        OffsetDateTime paidAt,
        OffsetDateTime createdAt,
        PaidMembership membership) {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    static PaymentDetailResponse of(PaymentView view) {
        return new PaymentDetailResponse(
                view.id(),
                view.transactionRef(),
                view.method(),
                view.status(),
                view.amount(),
                view.membership().price(),
                view.membership().price() - view.amount(),
                view.refundRequired(),
                local(view.paidAt()),
                local(view.createdAt()),
                PaidMembership.of(view.membership()));
    }

    static OffsetDateTime local(Instant instant) {
        return instant == null ? null : instant.atZone(VIETNAM).toOffsetDateTime();
    }

    /** Schema {@code Membership}. */
    record PaidMembership(
            long id,
            @JsonProperty("package") MembershipInfo.PackageInfo membershipPackage,
            MembershipStatus status,
            long price,
            LocalDate startDate,
            LocalDate endDate,
            OffsetDateTime paymentDeadline,
            Long previousMembershipId,
            String cancelReason,
            OffsetDateTime createdAt) {

        static PaidMembership of(MembershipInfo membership) {
            return new PaidMembership(
                    membership.id(),
                    membership.membershipPackage(),
                    membership.status(),
                    membership.price(),
                    membership.startDate(),
                    membership.endDate(),
                    local(membership.paymentDeadline()),
                    membership.previousId(),
                    membership.cancelReason(),
                    local(membership.createdAt()));
        }
    }
}

package com.gym.payment.application;

import com.gym.config.AuditService;
import com.gym.membership.MembershipApi;
import com.gym.payment.PaymentSucceeded;
import com.gym.payment.RefundRequired;
import com.gym.payment.domain.GatewayOutcome;
import com.gym.payment.domain.GatewayReport;
import com.gym.payment.domain.IpnDecision;
import com.gym.payment.domain.Payment;
import com.gym.payment.domain.PaymentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Áp dụng kết quả VNPay báo, chung cho IPN và đối soát. Mỗi phương thức là một transaction ngắn, khóa {@code payment}
 * trước tiên, không gọi mạng.
 */
@Component
class PaymentSettlement {

    private static final Logger log = LoggerFactory.getLogger(PaymentSettlement.class);
    private static final String AUDIT_TARGET = "Payment";

    private final PaymentRepository payments;
    private final MembershipApi memberships;
    private final AuditService audit;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    PaymentSettlement(
            PaymentRepository payments,
            MembershipApi memberships,
            AuditService audit,
            ApplicationEventPublisher events,
            Clock clock) {
        this.payments = payments;
        this.memberships = memberships;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    IpnDecision settle(GatewayReport report) {
        Payment payment = payments.lockByTransactionRef(report.transactionRef()).orElse(null);
        // Không đọc gói trước khi kích hoạt: bản đọc sớm có thể là trạng thái cũ, có trước khi khóa member.
        IpnDecision decision = IpnDecision.decide(
                true,
                payment == null ? null : payment.status(),
                payment == null ? 0 : payment.amount(),
                report.amount(),
                report.outcome(),
                () -> memberships.activatePaid(payment.membershipId()));
        switch (decision) {
            case MARK_SUCCESS_AND_ACTIVATE -> succeed(payment, report, false);
            case MARK_SUCCESS_REFUND_REQUIRED -> succeed(payment, report, true);
            case MARK_FAILED -> fail(payment, report);
            case INVALID_AMOUNT -> log.warn("VNPay báo sai số tiền của giao dịch {}", payment.transactionRef());
            default -> { }
        }
        return decision;
    }

    private void succeed(Payment payment, GatewayReport report, boolean refundRequired) {
        payment.succeed(report, refundRequired, clock.instant());
        long memberId = memberships.memberOf(payment.membershipId());
        if (refundRequired) {
            log.warn("Giao dịch {} đã nhận tiền nhưng gói không còn chờ thanh toán, cần hoàn tiền",
                    payment.transactionRef());
            record("REFUND_REQUIRED", payment, Map.of());
            events.publishEvent(
                    new RefundRequired(memberId, payment.id(), payment.membershipId(), payment.amount()));
        } else {
            events.publishEvent(
                    new PaymentSucceeded(memberId, payment.id(), payment.membershipId(), payment.amount()));
        }
    }

    private void fail(Payment payment, GatewayReport report) {
        payment.fail(report);
        if (report.outcome() == GatewayOutcome.SUSPICIOUS) {
            String status = report.payload().getOrDefault("vnp_TransactionStatus", "");
            log.warn("Giao dịch {} không thành công nhưng khách có thể đã bị trừ tiền (vnp_TransactionStatus {})",
                    payment.transactionRef(), status);
            record("PAYMENT_SUSPICIOUS", payment, Map.of("transactionStatus", status));
        }
    }

    private void record(String action, Payment payment, Map<String, Object> extra) {
        Map<String, Object> detail = new TreeMap<>(extra);
        detail.put("transactionRef", payment.transactionRef());
        detail.put("membershipId", payment.membershipId());
        detail.put("amount", payment.amount());
        audit.record(null, action, AUDIT_TARGET, payment.id(), detail);
    }

    /**
     * Giành lượt hỏi VNPay, để tác vụ và ứng dụng không cùng hỏi một lúc.
     *
     * @return {@code vnp_CreateDate} của giao dịch; trống khi đã có kết quả hoặc vừa hỏi xong
     */
    @Transactional
    Optional<Instant> claimCheck(String transactionRef, Instant realNow) {
        Payment payment = payments.lockByTransactionRef(transactionRef).orElseThrow();
        if (!payment.canCheck(realNow)) {
            return Optional.empty();
        }
        payment.checkedAt(realNow);
        return Optional.of(payment.gatewayCreatedAt());
    }

    /** VNPay báo khách chưa trả: chỉ kết luận khi link đã hết hạn một lúc. */
    @Transactional
    boolean abandonIfOver(String transactionRef, Instant realNow) {
        Payment payment = payments.lockByTransactionRef(transactionRef).orElseThrow();
        if (!payment.isAbandoned(realNow)) {
            return false;
        }
        payment.abandon();
        return true;
    }

    /**
     * Không hỏi được VNPay quá lâu sau khi link hết hạn. Chưa biết khách đã trả tiền hay chưa nên để lại nhật ký cho Admin
     * tra trên trang quản lý của VNPay; IPN đến muộn vẫn được ghi nhận.
     */
    @Transactional
    boolean giveUpIfUnverifiable(String transactionRef, Instant realNow, String reason) {
        Payment payment = payments.lockByTransactionRef(transactionRef).orElseThrow();
        if (!payment.isUnverifiable(realNow)) {
            return false;
        }
        payment.abandon();
        log.warn("Giao dịch {} chuyển thất bại vì không hỏi được VNPay ({}), cần tra trên trang quản lý của VNPay",
                transactionRef, reason);
        record("PAYMENT_UNVERIFIED", payment, Map.of("reason", reason));
        return true;
    }
}

package com.gym.payment.application;

import com.gym.config.AuditService;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.identity.IdentityApi;
import com.gym.membership.MembershipApi;
import com.gym.membership.MembershipApi.CounterSale;
import com.gym.membership.MembershipInfo;
import com.gym.membership.MembershipStatus;
import com.gym.payment.PaymentSucceeded;
import com.gym.payment.domain.Payment;
import com.gym.payment.domain.PaymentMethod;
import com.gym.payment.domain.PaymentRepository;
import com.gym.payment.domain.PaymentStatus;
import com.gym.payment.domain.TransactionRef;
import com.gym.payment.domain.VnpayGateway;
import com.gym.payment.domain.VnpayGateway.Link;
import com.gym.payment.domain.VnpayGateway.Order;
import com.gym.profile.MemberInfo;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Giao dịch của hội viên và tiền thu tại quầy. */
@Service
public class PaymentService {

    /** Link hết hạn trước gói, để IPN hoặc đối soát của người trả phút cuối tới kịp trước khi gói bị hủy. */
    private static final Duration LINK_ENDS_EARLIER = Duration.ofSeconds(90);
    private static final Duration SHORTEST_LINK = Duration.ofMinutes(1);

    private static final String TOO_LATE =
            "Không còn đủ thời gian để thanh toán gói này. Bạn hãy hủy gói rồi đăng ký lại";

    private final PaymentRepository payments;
    private final PaymentReconciler reconciler;
    private final VnpayGateway gateway;
    private final MembershipApi memberships;
    private final ProfileApi profiles;
    private final IdentityApi accounts;
    private final AuditService audit;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    PaymentService(
            PaymentRepository payments,
            PaymentReconciler reconciler,
            VnpayGateway gateway,
            MembershipApi memberships,
            ProfileApi profiles,
            IdentityApi accounts,
            AuditService audit,
            ApplicationEventPublisher events,
            Clock clock) {
        this.payments = payments;
        this.reconciler = reconciler;
        this.gateway = gateway;
        this.memberships = memberships;
        this.profiles = profiles;
        this.accounts = accounts;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Tạo giao dịch và link VNPay cho gói đang chờ của chính mình. Bấm lại thì có thêm giao dịch: cả hai cùng được trả
     * thì khoản sau được đánh dấu phải hoàn.
     */
    @Transactional
    public Checkout checkout(long userId, long membershipId, String clientIp) {
        MembershipInfo membership = memberships.find(membershipId)
                .filter(found -> isOwner(userId, found))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (membership.status() != MembershipStatus.PENDING_PAYMENT) {
            throw new BusinessException(ErrorCode.MEMBERSHIP_NOT_PAYABLE);
        }
        Instant now = clock.instant();
        // Hạn của gói theo Clock còn link theo giờ thật, nên chỉ chuyển khoảng thời gian còn lại.
        Duration validFor = Duration.between(now, membership.paymentDeadline()).minus(LINK_ENDS_EARLIER);
        if (validFor.compareTo(SHORTEST_LINK) < 0) {
            throw new BusinessException(
                    ErrorCode.MEMBERSHIP_NOT_PAYABLE, TOO_LATE, Map.of("reason", "NOT_ENOUGH_TIME"));
        }
        String transactionRef = TransactionRef.online(LocalDate.now(clock));
        Link link = gateway.createPaymentLink(new Order(
                transactionRef, membership.price(), "Thanh toan goi tap " + transactionRef, clientIp, validFor));
        Payment payment =
                payments.save(Payment.online(membership.id(), transactionRef, membership.price(), link, now));
        return new Checkout(payment.id(), transactionRef, link.url(), payment.amount(), link.expiresAt());
    }

    /** Còn chờ kết quả thì hỏi VNPay luôn. Không mở transaction vì có thể gọi mạng. */
    public PaymentView findMine(long userId, String transactionRef) {
        Payment payment = payments.findByTransactionRef(transactionRef)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        MembershipInfo membership = memberships.find(payment.membershipId()).orElseThrow();
        if (!isOwner(userId, membership)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (payment.status() != PaymentStatus.PENDING) {
            return PaymentView.of(payment, membership);
        }
        reconciler.reconcile(transactionRef);
        return PaymentView.of(
                payments.findByTransactionRef(transactionRef).orElseThrow(),
                memberships.find(payment.membershipId()).orElseThrow());
    }

    /**
     * Admin thu tiền tại quầy: gói và giao dịch được tạo cùng lúc.
     *
     * @param preferredTrainerId {@code null} nếu hội viên không có nguyện vọng
     * @param note chỉ lưu trong nhật ký, {@code null} nếu không có
     */
    @Transactional
    public PaymentView collectAtCounter(
            long adminId,
            long memberId,
            long packageId,
            Long preferredTrainerId,
            PaymentMethod method,
            String note) {
        MemberInfo member = profiles.findMember(memberId)
                .orElseThrow(() -> BusinessException.invalidField("memberId", "Không tìm thấy hội viên"));
        if (!accounts.isInService(member.userId())) {
            throw BusinessException.invalidField("memberId", "Tài khoản đang bị khóa hoặc chưa xác thực");
        }
        CounterSale sale = memberships.sellAtCounter(memberId, packageId, preferredTrainerId, adminId);
        MembershipInfo membership = sale.membership();
        Payment payment = payments.save(Payment.atCounter(
                membership.id(),
                TransactionRef.atCounter(LocalDate.now(clock)),
                method,
                membership.price(),
                adminId,
                clock.instant()));

        Map<String, Object> detail = new TreeMap<>(Map.of(
                "memberId", memberId,
                "packageId", packageId,
                "membershipId", membership.id(),
                "transactionRef", payment.transactionRef(),
                "method", method.name(),
                "amount", payment.amount()));
        if (note != null) {
            detail.put("note", note);
        }
        if (sale.cancelledMembershipId() != null) {
            detail.put("cancelledMembershipId", sale.cancelledMembershipId());
        }
        audit.record(adminId, "COUNTER_PAYMENT", "Payment", payment.id(), detail);
        events.publishEvent(new PaymentSucceeded(memberId, payment.id(), membership.id(), payment.amount()));
        return PaymentView.of(payment, membership);
    }

    private boolean isOwner(long userId, MembershipInfo membership) {
        return profiles.findMemberId(userId).filter(id -> id == membership.memberId()).isPresent();
    }
}

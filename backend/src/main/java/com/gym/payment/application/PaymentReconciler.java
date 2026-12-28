package com.gym.payment.application;

import com.gym.config.RealTime;
import com.gym.payment.PaymentApi;
import com.gym.payment.domain.GatewayReport;
import com.gym.payment.domain.GatewayUnavailableException;
import com.gym.payment.domain.IpnDecision;
import com.gym.payment.domain.PaymentRepository;
import com.gym.payment.domain.VnpayGateway;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Hỏi VNPay khi không nhận được IPN. Không mở transaction trong lúc gọi mạng: IPN đến đúng lúc đó không phải chờ khóa.
 *
 * <p>Dùng {@link RealTime} vì mọi mốc ở đây so với giờ đã gửi cho VNPay.
 */
@Service
class PaymentReconciler implements PaymentApi {

    private static final Logger log = LoggerFactory.getLogger(PaymentReconciler.class);
    private static final Duration WAIT_FOR_IPN = Duration.ofMinutes(5);

    private final PaymentRepository payments;
    private final PaymentSettlement settlement;
    private final VnpayGateway gateway;
    private final RealTime realTime;

    PaymentReconciler(
            PaymentRepository payments, PaymentSettlement settlement, VnpayGateway gateway, RealTime realTime) {
        this.payments = payments;
        this.settlement = settlement;
        this.gateway = gateway;
        this.realTime = realTime;
    }

    @Override
    public Reconciliation reconcilePending() {
        Instant now = realTime.now();
        int settled = 0;
        int failed = 0;
        for (String transactionRef : payments.findUnsettled(now.minus(WAIT_FOR_IPN), now)) {
            try {
                if (reconcile(transactionRef)) {
                    settled++;
                }
            } catch (RuntimeException e) {
                log.error("Lỗi khi đối soát giao dịch {}", transactionRef, e);
                failed++;
            }
        }
        return new Reconciliation(settled, failed);
    }

    /**
     * Hỏi nếu đã đến lúc.
     *
     * @return giao dịch vừa có kết quả
     */
    boolean reconcile(String transactionRef) {
        Instant createdAt = settlement.claimCheck(transactionRef, realTime.now()).orElse(null);
        if (createdAt == null) {
            return false;
        }
        IpnDecision decision;
        try {
            Optional<GatewayReport> report = gateway.query(transactionRef, createdAt);
            decision = report.map(settlement::settle).orElse(IpnDecision.STILL_PENDING);
        } catch (GatewayUnavailableException e) {
            log.warn("Chưa hỏi được VNPay về giao dịch {}: {}", transactionRef, e.getMessage());
            return settlement.giveUpIfUnverifiable(transactionRef, realTime.now(), e.getMessage());
        }
        log.info("Đối soát giao dịch {}: {}", transactionRef, decision);
        return switch (decision) {
            case STILL_PENDING -> settlement.abandonIfOver(transactionRef, realTime.now());
            case MARK_FAILED, MARK_SUCCESS_AND_ACTIVATE, MARK_SUCCESS_REFUND_REQUIRED -> true;
            default -> false;
        };
    }
}

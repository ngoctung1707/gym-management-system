package com.gym.job.application;

import com.gym.job.domain.JobName;
import com.gym.payment.PaymentApi;
import com.gym.payment.PaymentApi.Reconciliation;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/** Mỗi phút: hỏi VNPay về giao dịch chưa có kết quả, phòng khi IPN không tới (UC-PAY-01 E1). */
@Component
class ReconcilePaymentsJob implements ScheduledJob {

    private final PaymentApi payments;

    ReconcilePaymentsJob(PaymentApi payments) {
        this.payments = payments;
    }

    @Override
    public JobName name() {
        return JobName.RECONCILE_PAYMENTS;
    }

    /** Mốc giờ so với giờ thật đã gửi cho VNPay, không so với {@code businessDate} hay giờ giả lập. */
    @Override
    public JobResult run(LocalDate businessDate) {
        Reconciliation result = payments.reconcilePending();
        if (result.failed() > 0) {
            throw new IllegalStateException("Không đối soát được " + result.failed() + " giao dịch, xem log phía trên");
        }
        return JobResult.succeeded(result.settled());
    }
}

package com.gym.job.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.job.domain.JobStatus;
import com.gym.payment.PaymentTestSupport;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Phần của tác vụ; quy tắc đối soát nằm ở {@code ReconcilePaymentsTests}. */
class ReconcilePaymentsJobTests extends PaymentTestSupport {

    @Autowired
    private JobRunner runner;

    @Test
    void demGiaoDichDaCoKetQuaVaBaoLoi() throws Exception {
        Person ha = member("ha");
        String ref = checkout(ha, pending(ha));
        age(ref, Duration.ofMinutes(6));
        vnpay.transaction(PRICE, "00");
        events.failFor(ha.memberId());
        assertThat(runner.runOnDemand("reconcilePayments", TODAY).status()).isEqualTo(JobStatus.FAILED);

        events.reset();
        age(ref, Duration.ofMinutes(1));
        assertThat(runner.runOnDemand("reconcilePayments", TODAY)).satisfies(view -> {
            assertThat(view.status()).isEqualTo(JobStatus.SUCCEEDED);
            assertThat(view.processedCount()).isOne();
        });
        assertThat(paymentStatus(ref)).isEqualTo("SUCCESS");
    }
}

package com.gym.payment.api;

import com.gym.payment.application.Checkout;
import java.time.OffsetDateTime;

/** Schema {@code PaymentCheckout}. */
record PaymentCheckoutResponse(
        long paymentId, String transactionRef, String paymentUrl, long amount, OffsetDateTime expiresAt) {

    static PaymentCheckoutResponse of(Checkout checkout) {
        return new PaymentCheckoutResponse(
                checkout.paymentId(),
                checkout.transactionRef(),
                checkout.paymentUrl(),
                checkout.amount(),
                PaymentDetailResponse.local(checkout.expiresAt()));
    }
}

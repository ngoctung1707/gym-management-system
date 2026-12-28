package com.gym.payment.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import com.gym.payment.application.PaymentService;
import com.gym.payment.domain.PaymentMethod;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CounterPaymentController {

    private final PaymentService payments;

    CounterPaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @PostMapping("/api/admin/counter-payments")
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission("payment:counter")
    PaymentDetailResponse recordCounterPayment(
            @AuthenticationPrincipal CurrentUser current, @Valid @RequestBody CounterPaymentRequest request) {
        return PaymentDetailResponse.of(payments.collectAtCounter(
                current.userId(),
                request.memberId(),
                request.packageId(),
                request.preferredTrainerId(),
                PaymentMethod.valueOf(request.method()),
                request.note()));
    }
}

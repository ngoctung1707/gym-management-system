package com.gym.payment.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import com.gym.payment.application.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me/payments")
class MyPaymentController {

    /** VNPay đòi địa chỉ từ 7 ký tự, {@code ::1} không dùng được. */
    private static final String IPV4 = "\\d{1,3}(\\.\\d{1,3}){3}";

    private final PaymentService payments;

    MyPaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission("payment:write:own")
    PaymentCheckoutResponse createPayment(
            @AuthenticationPrincipal CurrentUser current,
            @Valid @RequestBody CreatePaymentRequest request,
            HttpServletRequest http) {
        String clientIp = http.getRemoteAddr().matches(IPV4) ? http.getRemoteAddr() : "127.0.0.1";
        return PaymentCheckoutResponse.of(payments.checkout(current.userId(), request.membershipId(), clientIp));
    }

    @GetMapping("/{transactionRef}")
    @EndpointPermission("payment:read:own")
    PaymentDetailResponse getMyPayment(
            @AuthenticationPrincipal CurrentUser current, @PathVariable String transactionRef) {
        return PaymentDetailResponse.of(payments.findMine(current.userId(), transactionRef));
    }
}

package com.gym.payment.domain;

/** Hỏi VNPay không được: chưa biết khách đã trả tiền hay chưa, phải hỏi lại sau. */
public class GatewayUnavailableException extends RuntimeException {

    public GatewayUnavailableException(String message) {
        super(message);
    }
}

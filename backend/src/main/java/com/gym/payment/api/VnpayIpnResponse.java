package com.gym.payment.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gym.payment.domain.IpnDecision;

/** Tên trường viết hoa theo quy định của VNPay. */
record VnpayIpnResponse(@JsonProperty("RspCode") String rspCode, @JsonProperty("Message") String message) {

    static VnpayIpnResponse of(IpnDecision decision) {
        return new VnpayIpnResponse(decision.rspCode(), decision.message());
    }
}

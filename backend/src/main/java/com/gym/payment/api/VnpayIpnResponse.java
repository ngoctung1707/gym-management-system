package com.gym.payment.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gym.payment.application.IpnResult;

/** Tên trường viết hoa theo quy định của VNPay. */
record VnpayIpnResponse(@JsonProperty("RspCode") String rspCode, @JsonProperty("Message") String message) {

    static VnpayIpnResponse of(IpnResult result) {
        return new VnpayIpnResponse(result.code(), result.message());
    }
}

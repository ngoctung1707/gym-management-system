package com.gym.payment.api;

import com.gym.config.EndpointPermission;
import com.gym.payment.application.VnpayIpnService;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class VnpayIpnController {

    private final VnpayIpnService ipn;

    VnpayIpnController(VnpayIpnService ipn) {
        this.ipn = ipn;
    }

    @GetMapping("/api/payments/vnpay/ipn")
    @EndpointPermission(EndpointPermission.GATEWAY)
    VnpayIpnResponse receiveVnpayIpn(@RequestParam MultiValueMap<String, String> query) {
        return VnpayIpnResponse.of(ipn.receive(query));
    }
}

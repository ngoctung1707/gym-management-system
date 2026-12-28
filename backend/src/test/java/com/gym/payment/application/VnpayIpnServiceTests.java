package com.gym.payment.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.payment.domain.GatewayReport;
import com.gym.payment.domain.IpnDecision;
import com.gym.payment.domain.VnpayGateway;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class VnpayIpnServiceTests {

    /** VNPay sẽ gửi lại, nên không được để lỗi thành HTTP 500. */
    @Test
    void thieuKhoaHoacLoiBatNgoTra99() {
        VnpayIpnService service = new VnpayIpnService(new VnpayGateway() {
            @Override
            public Link createPaymentLink(Order order) {
                throw new UnsupportedOperationException();
            }

            @Override
            public boolean isAuthentic(Map<String, String> params) {
                throw new IllegalStateException("Chưa cấu hình VNPAY_HASH_SECRET");
            }

            @Override
            public Optional<GatewayReport> query(String transactionRef, Instant createdAt) {
                throw new UnsupportedOperationException();
            }
        }, null);

        assertThat(service.receive(Map.of("vnp_TxnRef", List.of("GD-1")))).isEqualTo(IpnDecision.ERROR);
        assertThat(IpnDecision.ERROR.rspCode()).isEqualTo("99");
    }
}

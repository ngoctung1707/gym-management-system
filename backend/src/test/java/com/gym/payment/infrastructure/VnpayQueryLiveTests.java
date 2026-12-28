package com.gym.payment.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.LiveReport;
import com.gym.config.RealTime;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Tách khỏi {@link VnpayGatewayLiveTests}: hỏi kết quả hỏng thì vẫn thử được thanh toán và IPN. */
@Tag("live")
class VnpayQueryLiveTests {

    /** Hỏi mã chắc chắn không có: trả lời 91 nghĩa là VNPay nhận đúng mã website, chữ ký và máy được phép hỏi. */
    @Test
    void hoiKetQuaGiaoDich() throws Exception {
        VnpayGatewayAdapter gateway = VnpayGatewayLiveTests.gateway();

        LiveReport.measure("VNPAY hoi ket qua", () -> {
            assertThat(gateway.query("KHONG-CO-" + System.currentTimeMillis(), new RealTime().now())).isEmpty();
            return null;
        });
    }
}

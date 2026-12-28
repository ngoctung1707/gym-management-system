package com.gym.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.gym.payment.domain.VnpayGateway.Link;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PaymentTests {

    private static final Instant SENT = Instant.parse("2026-12-28T03:00:00Z");
    private static final Instant EXPIRES = SENT.plus(Duration.ofMinutes(10));
    private static final Instant NOW = Instant.parse("2030-03-04T02:00:00Z");
    private static final GatewayReport REPORT =
            GatewayReport.of(Map.of("vnp_TxnRef", "GD-1", "vnp_Amount", "100", "vnp_TransactionNo", "9"),
                    GatewayOutcome.PAID);

    @Test
    void chiThanhCongMotLanNhungDuocThanhCongSauThatBai() {
        Payment payment = online();
        payment.fail(REPORT);
        assertThat(payment.status()).isEqualTo(PaymentStatus.FAILED);
        assertThatIllegalStateException().isThrownBy(payment::abandon);

        payment.succeed(REPORT, true, NOW);
        assertThat(payment.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(payment.refundRequired()).isTrue();
        assertThat(payment.paidAt()).isEqualTo(NOW);
        assertThatIllegalStateException().isThrownBy(() -> payment.succeed(REPORT, false, NOW));
        assertThatIllegalStateException().isThrownBy(() -> payment.fail(REPORT));
    }

    @Test
    void khongHoiVnpayDonDap() {
        Payment payment = online();
        assertThat(payment.canCheck(SENT.plusSeconds(29))).isFalse();
        assertThat(payment.canCheck(SENT.plusSeconds(30))).isTrue();

        payment.checkedAt(SENT.plusSeconds(30));
        assertThat(payment.canCheck(SENT.plusSeconds(59))).isFalse();
        assertThat(payment.canCheck(SENT.plusSeconds(60))).isTrue();
    }

    @Test
    void quaLauThiHoiThuaRaNhungKhongBoHan() {
        Payment payment = online();
        Instant late = EXPIRES.plus(Duration.ofHours(2));
        payment.checkedAt(late.minusSeconds(60));
        assertThat(payment.canCheck(late.minusSeconds(30))).as("lần hỏi để kết luận không bị giãn ra").isTrue();
        payment.checkedAt(late);

        assertThat(payment.canCheck(late.plus(Duration.ofMinutes(59)))).isFalse();
        assertThat(payment.canCheck(late.plus(Duration.ofHours(1)))).isTrue();
        assertThat(payment.canCheck(late.plus(Duration.ofDays(30)))).isTrue();
    }

    @Test
    void daCoKetQuaThiKhongHoiNua() {
        Payment payment = online();
        payment.succeed(REPORT, false, NOW);

        assertThat(payment.canCheck(EXPIRES)).isFalse();
        assertThat(payment.isAbandoned(EXPIRES.plus(Duration.ofDays(1)))).isFalse();
    }

    @Test
    void choBaPhutSauKhiLinkHetHanMoiKetLuan() {
        assertThat(online().isAbandoned(EXPIRES.plusSeconds(179))).isFalse();
        assertThat(online().isAbandoned(EXPIRES.plusSeconds(180))).isTrue();
    }

    @Test
    void khongHoiDuocThiCho60PhutMoiKetLuan() {
        Instant limit = EXPIRES.plus(Duration.ofMinutes(60));
        assertThat(online().isUnverifiable(limit.minusSeconds(1))).isFalse();
        assertThat(online().isUnverifiable(limit)).isTrue();

        Payment paid = online();
        paid.succeed(REPORT, false, NOW);
        assertThat(paid.isUnverifiable(limit)).isFalse();
    }

    @Test
    void taiQuayThiThanhCongNgay() {
        Payment payment = Payment.atCounter(1L, "TQ-1", PaymentMethod.CASH, 1_000, 2L, NOW);
        assertThat(payment.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(payment.paidAt()).isEqualTo(NOW);
        assertThat(payment.canCheck(NOW.plus(Duration.ofDays(1)))).isFalse();
        assertThatIllegalArgumentException().isThrownBy(
                () -> Payment.atCounter(1L, "TQ-1", PaymentMethod.VNPAY, 1_000, 2L, NOW));
    }

    private static Payment online() {
        return Payment.online(1L, "GD-1", 1, new Link("https://pay.example.com", SENT, EXPIRES), NOW);
    }
}

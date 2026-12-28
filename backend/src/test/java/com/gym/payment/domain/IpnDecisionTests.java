package com.gym.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Tag("algorithm")
class IpnDecisionTests {

    @TestFactory
    Stream<DynamicTest> khopCaKiemThu() {
        JsonNode cases = JsonMapper.shared()
                .readTree(Path.of("src/test/resources/ca-kiem-thu/07-goi-lich-thanh-toan.json").toFile())
                .get("ipnDecision");
        assertThat(cases.size()).isEqualTo(7);
        return cases.valueStream().map(sample -> DynamicTest.dynamicTest(sample.get("ten").asString(), () -> {
            JsonNode input = sample.get("dauVao");
            JsonNode payment = input.get("payment");
            IpnDecision decision = IpnDecision.decide(
                    input.get("signatureValid").asBoolean(),
                    payment.isNull() ? null : PaymentStatus.valueOf(payment.get("status").asString()),
                    payment.isNull() ? 0 : payment.get("amount").asLong(),
                    input.get("vnpAmount").asLong(),
                    input.get("gatewaySuccess").asBoolean() ? GatewayOutcome.PAID : GatewayOutcome.FAILED,
                    () -> input.get("membershipStatus").asString().equals("PENDING_PAYMENT"));

            assertThat(decision.rspCode()).isEqualTo(sample.at("/ketQua/rspCode").asString());
            assertThat(decision.name().startsWith("MARK_") ? decision.name() : "NONE")
                    .isEqualTo(sample.at("/ketQua/action").asString());
        }));
    }

    /** Khách bị trừ tiền mà VNPay chưa ghi nhận: không kích hoạt gói. */
    @ParameterizedTest
    @EnumSource(value = GatewayOutcome.class, names = {"FAILED", "SUSPICIOUS"})
    void khongThanhCongThiKhongKichHoat(GatewayOutcome outcome) {
        assertThat(decide(PaymentStatus.PENDING, outcome)).isEqualTo(IpnDecision.MARK_FAILED);
        assertThat(decide(PaymentStatus.FAILED, outcome)).isEqualTo(IpnDecision.ALREADY_CONFIRMED);
        assertThat(decide(PaymentStatus.SUCCESS, outcome)).isEqualTo(IpnDecision.ALREADY_CONFIRMED);
    }

    @Test
    void chuaHoanTatThiChuaKetLuan() {
        assertThat(decide(PaymentStatus.PENDING, GatewayOutcome.UNFINISHED)).isEqualTo(IpnDecision.STILL_PENDING);
        assertThat(IpnDecision.STILL_PENDING.rspCode()).isEqualTo("00");
        assertThat(decide(PaymentStatus.FAILED, GatewayOutcome.UNFINISHED)).isEqualTo(IpnDecision.ALREADY_CONFIRMED);
    }

    /** Chỉ {@code 00} ở cả hai mã mới là đã trả tiền. */
    @ParameterizedTest
    @CsvSource(nullValues = "null", value = {
        "00, 00, PAID", "00, 01, UNFINISHED", "00, 02, FAILED", "00, 04, SUSPICIOUS", "00, 07, SUSPICIOUS",
        "07, 00, SUSPICIOUS", "24, 02, FAILED", "24, 00, FAILED", "00, null, FAILED", "null, 00, FAILED",
        "null, null, FAILED", "00, 05, SUSPICIOUS", "00, 06, SUSPICIOUS", "00, 09, SUSPICIOUS", "00, 99, FAILED"
    })
    void docHaiMaCuaVnpay(String responseCode, String transactionStatus, GatewayOutcome expected) {
        assertThat(GatewayOutcome.of(responseCode, transactionStatus)).isEqualTo(expected);
    }

    private static IpnDecision decide(PaymentStatus status, GatewayOutcome outcome) {
        return IpnDecision.decide(true, status, 1_000, 100_000, outcome, () -> fail("không được kích hoạt gói"));
    }
}

package com.gym.payment.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.gym.config.RealTime;
import com.gym.payment.FakeVnpay;
import com.gym.payment.FakeVnpay.Reply;
import com.gym.payment.domain.GatewayOutcome;
import com.gym.payment.domain.GatewayReport;
import com.gym.payment.domain.GatewayUnavailableException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.function.Function;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** {@code querydr}: hỏi kết quả một giao dịch. */
class VnpayQueryTests {

    private static final FakeVnpay vnpay = new FakeVnpay();
    private static final Instant NOW = Instant.parse("2026-12-28T17:30:05.750Z");
    private static final Instant CREATED_AT = Instant.parse("2026-12-28T17:20:00Z");

    private final VnpayGatewayAdapter gateway = gateway(vnpay.url());

    @BeforeEach
    void reset() {
        vnpay.reset();
    }

    @AfterAll
    static void stop() {
        vnpay.stop();
    }

    @Test
    void yeuCauDuTruongVaKyDungThuTu() throws Exception {
        gateway.query("GD-1", CREATED_AT);
        gateway.query("GD-1", CREATED_AT);

        Map<String, String> request = vnpay.requests.getFirst();
        String id = request.get("vnp_RequestId");
        assertThat(id).matches("[0-9a-f]{32}").isNotEqualTo(vnpay.requests.get(1).get("vnp_RequestId"));
        assertThat(request).containsExactlyInAnyOrderEntriesOf(Map.of(
                "vnp_RequestId", id,
                "vnp_Version", "2.1.0",
                "vnp_Command", "querydr",
                "vnp_TmnCode", FakeVnpay.TMN_CODE,
                "vnp_TxnRef", "GD-1",
                "vnp_TransactionDate", "20261229002000",
                "vnp_CreateDate", "20261229003005",
                "vnp_IpAddr", "127.0.0.1",
                "vnp_OrderInfo", "Truy van GD-1",
                "vnp_SecureHash", hmac(id + "|2.1.0|querydr|" + FakeVnpay.TMN_CODE
                        + "|GD-1|20261229002000|20261229003005|127.0.0.1|Truy van GD-1")));
    }

    /** {@code vnp_ResponseCode = 00} chỉ là hỏi được, kết quả nằm ở {@code vnp_TransactionStatus}. */
    @ParameterizedTest
    @CsvSource({
        "00, 01, PAID", "01, 01, UNFINISHED", "02, 01, FAILED", "04, 01, SUSPICIOUS", "07, 01, SUSPICIOUS",
        "00, 02, SUSPICIOUS", "00, 03, SUSPICIOUS"
    })
    void ketQuaTheoTrangThaiGiaoDich(String status, String type, GatewayOutcome expected) {
        vnpay.answer(Map.of(
                "vnp_Amount", "150000000", "vnp_TransactionStatus", status, "vnp_TransactionType", type));

        GatewayReport report = gateway.query("GD-1", CREATED_AT).orElseThrow();

        assertThat(report.outcome()).isEqualTo(expected);
        assertThat(report.transactionRef()).isEqualTo("GD-1");
        assertThat(report.transactionNo()).isEqualTo("14226112");
        assertThat(report.payload()).doesNotContainKey("vnp_SecureHash");
    }

    @Test
    void khongCoGiaoDichThiTrong() {
        assertThat(gateway.query("GD-1", CREATED_AT)).isEmpty();
        vnpay.respond(request -> new Reply(200, "{\"vnp_ResponseCode\":\"91\",\"vnp_Message\":\"Not found\"}"));
        assertThat(gateway.query("GD-1", CREATED_AT)).as("báo lỗi không kèm chữ ký").isEmpty();
        vnpay.respond(request -> new Reply(200, "{\"vnp_ResponseCode\":\"91\",\"vnp_SecureHash\":\"abc\"}"));
        assertUnavailable("91");
    }

    @ParameterizedTest
    @ValueSource(strings = {"02", "03", "94", "97", "99"})
    void vnpayBaoLoiThiChuaBietKetQua(String code) {
        vnpay.answer(Map.of("vnp_ResponseCode", code, "vnp_TransactionStatus", "00"));

        assertUnavailable("");
    }

    @Test
    void saiChuKyHoacGiaoDichKhacThiKhongTin() {
        vnpay.respond(request -> changed(request, body -> body.replace("\"vnp_BankCode\":\"NCB\"",
                "\"vnp_BankCode\":\"VCB\"")));
        assertUnavailable("sai chữ ký");
        vnpay.respond(request -> changed(request, body -> body.replaceAll("\"vnp_SecureHash\":\"\\w+\"",
                "\"vnp_SecureHash\":null")));
        assertUnavailable("sai chữ ký");
        vnpay.answer(Map.of("vnp_TxnRef", "GD-2"));
        assertUnavailable("giao dịch khác");
        vnpay.answer(Map.of("vnp_TmnCode", "KHAC"));
        assertUnavailable("giao dịch khác");
    }

    @Test
    void loiMangHoacPhanHoiHongThiChuaBietKetQua() {
        vnpay.respond(request -> new Reply(503, "bao tri"));
        assertUnavailable("503");
        vnpay.respond(request -> new Reply(200, "<html>"));
        assertUnavailable("JSON");
        vnpay.respond(request -> new Reply(200, "[]"));
        assertUnavailable("");
        vnpay.respond(request -> new Reply(200, ""));
        assertUnavailable("");
        assertThatExceptionOfType(GatewayUnavailableException.class)
                .isThrownBy(() -> gateway("http://127.0.0.1:1").query("GD-1", CREATED_AT));
    }

    @Test
    void chamQuaThiDung() {
        vnpay.respond(request -> {
            try {
                Thread.sleep(3_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return new Reply(200, "{}");
        });
        long start = System.nanoTime();

        assertUnavailable("");
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofMillis(2_500));
    }

    @Test
    void khongGoiKhiDangMoTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            assertThatIllegalStateException().isThrownBy(() -> gateway.query("GD-1", CREATED_AT));
        } finally {
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
        assertThat(vnpay.requests).isEmpty();
    }

    private void assertUnavailable(String reason) {
        assertThatExceptionOfType(GatewayUnavailableException.class)
                .isThrownBy(() -> gateway.query("GD-1", CREATED_AT)).withMessageContaining(reason);
    }

    private static Reply changed(Map<String, String> request, Function<String, String> change) {
        Reply reply = FakeVnpay.signed(request, Map.of("vnp_TransactionStatus", "00"));
        String body = change.apply(reply.body());
        assertThat(body).isNotEqualTo(reply.body());
        return new Reply(200, body);
    }

    private static VnpayGatewayAdapter gateway(String queryUrl) {
        RealTime realTime = new RealTime() {
            @Override
            public Instant now() {
                return NOW;
            }
        };
        return new VnpayGatewayAdapter(realTime, "https://pay.example.com", queryUrl, FakeVnpay.TMN_CODE,
                FakeVnpay.SECRET, "https://demo.example.com", Duration.ofSeconds(1));
    }

    private static String hmac(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec(FakeVnpay.SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}

package com.gym.payment.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.gym.config.RealTime;
import com.gym.payment.domain.VnpayGateway.Link;
import com.gym.payment.domain.VnpayGateway.Order;
import com.gym.payment.domain.VnpaySignature;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class VnpayGatewayAdapterTests {

    private static final String SECRET = "KHOA-GIA";
    private static final String RETURN_URL = "https://demo.example.com/api/payments/vnpay/return";

    /** 17:30:05 giờ UTC là 00:30:05 ngày hôm sau ở Việt Nam. */
    private static final Instant NOW = Instant.parse("2026-12-28T17:30:05.750Z");

    private final RealTime realTime = new RealTime() {
        @Override
        public Instant now() {
            return NOW;
        }
    };

    private final VnpayGatewayAdapter gateway = gateway("DEMOTMN1", SECRET, RETURN_URL);

    @Test
    void taoUrlDuThamSoVaDungChuKy() {
        Link link = gateway.createPaymentLink(order("GD-1", 10_000, "Goi 3 thang", "127.0.0.1"));
        Map<String, String> params = queryOf(link.url());
        String signed = params.remove("vnp_SecureHash");

        assertThat(link.url()).startsWith("https://pay.example.com/vpcpay.html?vnp_Amount=1000000&");
        assertThat(params).containsExactlyInAnyOrderEntriesOf(Map.ofEntries(
                Map.entry("vnp_Version", "2.1.0"),
                Map.entry("vnp_Command", "pay"),
                Map.entry("vnp_TmnCode", "DEMOTMN1"),
                Map.entry("vnp_Amount", "1000000"),
                Map.entry("vnp_CurrCode", "VND"),
                Map.entry("vnp_TxnRef", "GD-1"),
                Map.entry("vnp_OrderInfo", "Goi 3 thang"),
                Map.entry("vnp_OrderType", "other"),
                Map.entry("vnp_Locale", "vn"),
                Map.entry("vnp_ReturnUrl", RETURN_URL),
                Map.entry("vnp_IpAddr", "127.0.0.1"),
                Map.entry("vnp_CreateDate", "20261229003005"),
                Map.entry("vnp_ExpireDate", "20261229004505")));
        assertThat(new VnpaySignature(SECRET).matches(params, signed)).isTrue();
        assertThat(link.createdAt()).as("đúng giờ đã gửi, để hỏi lại sau").isEqualTo(Instant.parse("2026-12-28T17:30:05Z"));
        assertThat(link.expiresAt()).isEqualTo(Instant.parse("2026-12-28T17:45:05Z"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Gói 3 tháng", "Goi 3 thang & PT", "Goi:3", ""})
    void noiDungCoDauHoacKyTuDacBietBiTuChoi(String description) {
        assertThatIllegalArgumentException().isThrownBy(() -> order("GD-1", 10_000, description, "127.0.0.1"));
    }

    @ParameterizedTest
    @CsvSource({
        "'', 10000, 127.0.0.1", "GD 1, 10000, 127.0.0.1", "GD-1, 0, 127.0.0.1", "GD-1, -1, 127.0.0.1",
        "GD-1, 10000000000, 127.0.0.1", "GD-1, 10000, ::1", "GD-1, 10000, khong-phai-ip"
    })
    void duLieuNgoaiGioiHanCuaVnpayBiTuChoi(String transactionRef, long amount, String clientIp) {
        assertThatIllegalArgumentException().isThrownBy(() -> order(transactionRef, amount, "Goi", clientIp));
    }

    @Test
    void thieuCauHinhThiBaoDungTenBien() {
        Order order = order("GD-1", 10_000, "Goi", "127.0.0.1");

        assertThatIllegalStateException()
                .isThrownBy(() -> gateway("", SECRET, "").createPaymentLink(order))
                .withMessageContaining("VNPAY_TMN_CODE").withMessageContaining("VNPAY_RETURN_URL")
                .withMessageNotContaining("VNPAY_HASH_SECRET");
        assertThatIllegalStateException()
                .isThrownBy(() -> gateway("DEMOTMN1", "", RETURN_URL).isAuthentic(Map.of()))
                .withMessageContaining("VNPAY_HASH_SECRET");
    }

    private VnpayGatewayAdapter gateway(String tmnCode, String secret, String returnUrl) {
        return new VnpayGatewayAdapter(
                realTime, "https://pay.example.com/vpcpay.html", "http://127.0.0.1:1", tmnCode, secret, returnUrl);
    }

    private static Order order(String transactionRef, long amount, String description, String clientIp) {
        return new Order(transactionRef, amount, description, clientIp, Duration.ofMinutes(15));
    }

    private static Map<String, String> queryOf(String url) {
        Map<String, String> params = new HashMap<>();
        for (String pair : URI.create(url).getRawQuery().split("&")) {
            String[] parts = pair.split("=", 2);
            params.put(parts[0], URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
        }
        return params;
    }
}

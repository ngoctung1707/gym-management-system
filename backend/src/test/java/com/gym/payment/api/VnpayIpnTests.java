package com.gym.payment.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.TestcontainersConfiguration;
import com.gym.payment.domain.VnpaySignature;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Gọi qua Tomcat thật, không đăng nhập, vì chữ ký phụ thuộc cách máy chủ giải mã query. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class VnpayIpnTests {

    @LocalServerPort
    private int port;

    @Value("${gym.vnpay.hash-secret}")
    private String secret;

    /** Hai ca đầu của {@code ipnDecision}. Đủ bảy ca trên giao dịch thật ở {@code IpnSettlementTests}. */
    @Test
    void khopHaiCaChuaCanGiaoDich() throws Exception {
        JsonNode cases = JsonMapper.shared()
                .readTree(Path.of("src/test/resources/ca-kiem-thu/07-goi-lich-thanh-toan.json").toFile())
                .get("ipnDecision");
        for (int i = 0; i < 2; i++) {
            JsonNode input = cases.get(i).get("dauVao");
            Map<String, String> params = params();
            params.put("vnp_Amount", input.get("vnpAmount").asString());
            String signature = input.get("signatureValid").asBoolean() ? sign(params) : "0".repeat(128);

            assertRspCode(send(params, signature), cases.get(i).at("/ketQua/rspCode").asString());
        }
    }

    @Test
    void dungMauPhanHoi() throws Exception {
        HttpResponse<String> response = send(params(), sign(params()));

        assertThat(response.headers().firstValue("Content-Type").orElseThrow()).startsWith("application/json");
        assertThat(response.body()).isEqualTo("{\"RspCode\":\"01\",\"Message\":\"Order not found\"}");
    }

    @Test
    void ghiLogKhiChuKyDung(CapturedOutput output) throws Exception {
        send(params(), sign(params()));

        assertThat(output).contains("GD-IPN-1").doesNotContain(secret);
    }

    @Test
    void thamSoLaKhongAnhHuongChuKy() throws Exception {
        assertRspCode(get(VnpaySignature.hashData(params()) + "&vnp_SecureHash=" + sign(params()) + "&utm=1"), "01");
    }

    @Test
    void thieuChuKyHoacSuaDuLieu(CapturedOutput output) throws Exception {
        String signature = sign(params());
        Map<String, String> changed = params();
        changed.put("vnp_TxnRef", "KE-GIAN");

        assertRspCode(get(""), "97");
        assertRspCode(get(VnpaySignature.hashData(params())), "97");
        assertRspCode(send(changed, signature), "97");
        assertThat(output).contains("sai chữ ký").doesNotContain("KE-GIAN");
    }

    /** Không để người gửi chọn giá trị nào được ký, giá trị nào được dùng. */
    @Test
    void thamSoLapLaiBiTuChoi() throws Exception {
        String signed = VnpaySignature.hashData(params()) + "&vnp_SecureHash=" + sign(params());

        assertRspCode(get(signed + "&vnp_Amount=100"), "97");
        assertRspCode(get("vnp_Amount=100&" + signed), "97");
        assertRspCode(get(signed + "&vnp_SecureHash=abc"), "97");
    }

    private static Map<String, String> params() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("vnp_TmnCode", "DEMOTMN1");
        params.put("vnp_Amount", "1000000");
        params.put("vnp_BankCode", "NCB");
        params.put("vnp_OrderInfo", "Goi 3 thang + PT: 50%");
        params.put("vnp_TransactionNo", "14226112");
        params.put("vnp_ResponseCode", "00");
        params.put("vnp_TransactionStatus", "00");
        params.put("vnp_TxnRef", "GD-IPN-1");
        return params;
    }

    private String sign(Map<String, String> params) {
        return new VnpaySignature(secret).sign(params);
    }

    private HttpResponse<String> send(Map<String, String> params, String signature) throws Exception {
        return get(VnpaySignature.hashData(params) + "&vnp_SecureHashType=HMACSHA512&vnp_SecureHash=" + signature);
    }

    private HttpResponse<String> get(String query) throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + port + "/api/payments/vnpay/ipn?" + query);
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    private static void assertRspCode(HttpResponse<String> response, String expected) {
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(JsonMapper.shared().readTree(response.body()).get("RspCode").asString()).isEqualTo(expected);
    }
}

package com.gym.payment.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.LiveReport;
import com.gym.config.RealTime;
import com.gym.payment.domain.VnpayGateway.Order;
import com.gym.payment.domain.VnpaySignature;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Kiểm tra backend và tunnel đã sẵn sàng nhận IPN, rồi tạo URL thanh toán thật cho người chạy mở. */
@Tag("live")
class VnpayGatewayLiveTests {

    private static final String PAY_URL = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    private static final String QUERY_URL = "https://sandbox.vnpayment.vn/merchant_webapi/api/transaction";

    @Test
    void backendDangChayNhanDungKhoa() throws Exception {
        String url = LiveReport.env("LIVE_BACKEND_URL") + "/api/payments/vnpay/ipn";
        LiveReport.measure("VNPAY backend dung khoa", () -> sendSelfSignedIpn(url));
    }

    /** {@code VNPAY_RETURN_URL} và địa chỉ IPN cùng tên miền tunnel. */
    @Test
    void tunnelToiDuocBackend() throws Exception {
        String returnUrl = LiveReport.env("VNPAY_RETURN_URL");
        LiveReport.measure("VNPAY tunnel toi backend", () -> {
            assertThat(returnUrl.matches("https://[^/]+/api/payments/vnpay/return"))
                    .withFailMessage("VNPAY_RETURN_URL phải có dạng https://<tên miền tunnel>/api/payments/vnpay/return")
                    .isTrue();
            return sendSelfSignedIpn(returnUrl.replaceFirst("/return$", "/ipn"));
        });
    }

    /** Ghi URL ra tệp thay vì in, vì URL chứa giá trị trong {@code .env}. */
    @Test
    void taoUrlThanhToan() throws Exception {
        VnpayGatewayAdapter gateway = gateway();
        Path file = Path.of(LiveReport.env("LIVE_VNPAY_URL_FILE"));
        Order order = new Order(
                LiveReport.env("LIVE_VNPAY_REF"), 10_000, "Thu ket noi T0 08", "127.0.0.1", Duration.ofMinutes(15));

        LiveReport.measure("VNPAY tao URL", () -> Files.writeString(file, gateway.createPaymentLink(order).url()));
    }

    /** Hỏi mã chắc chắn không có: trả lời 91 nghĩa là VNPay nhận đúng mã website, chữ ký và máy được phép hỏi. */
    @Test
    void hoiKetQuaGiaoDich() throws Exception {
        VnpayGatewayAdapter gateway = gateway();

        LiveReport.measure("VNPAY hoi ket qua", () -> {
            assertThat(gateway.query("KHONG-CO-" + System.currentTimeMillis(), new RealTime().now())).isEmpty();
            return null;
        });
    }

    private static VnpayGatewayAdapter gateway() {
        return new VnpayGatewayAdapter(
                new RealTime(), PAY_URL, QUERY_URL, LiveReport.env("VNPAY_TMN_CODE"),
                LiveReport.env("VNPAY_HASH_SECRET"), LiveReport.env("VNPAY_RETURN_URL"));
    }

    /** Trả 01 nghĩa là chữ ký đúng: backend đang chạy mã mới và dùng cùng khóa. */
    private static Void sendSelfSignedIpn(String url) throws Exception {
        Map<String, String> params = Map.of("vnp_TxnRef", "TU-KIEM-TRA", "vnp_ResponseCode", "99");
        String query = VnpaySignature.hashData(params) + "&" + VnpaySignature.PARAMETER + "="
                + new VnpaySignature(LiveReport.env("VNPAY_HASH_SECRET")).sign(params);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url + "?" + query))
                .timeout(Duration.ofSeconds(15)).build();
        HttpResponse<String> response;
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()) {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (java.io.IOException e) {
            // Không in thông điệp gốc: có thể chứa tên miền lấy từ .env.
            throw new AssertionError("Khong ket noi duoc (" + e.getClass().getSimpleName() + ")");
        }
        String meaning = response.body().contains("\"97\"") ? "backend dung khoa khac"
                : response.body().contains("\"99\"") ? "backend chua nhan VNPAY_HASH_SECRET"
                : response.body().contains("\"01\"") ? "" : "backend chua chay ban moi";
        assertThat(meaning).withFailMessage("HTTP " + response.statusCode() + ", " + meaning).isEmpty();
        return null;
    }
}

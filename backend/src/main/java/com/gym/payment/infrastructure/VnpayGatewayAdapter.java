package com.gym.payment.infrastructure;

import com.gym.config.ExternalCalls;
import com.gym.config.RealTime;
import com.gym.payment.domain.GatewayOutcome;
import com.gym.payment.domain.GatewayReport;
import com.gym.payment.domain.GatewayUnavailableException;
import com.gym.payment.domain.VnpayGateway;
import com.gym.payment.domain.VnpaySignature;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Dùng {@link RealTime}: VNPay từ chối giao dịch có giờ tạo, giờ hết hạn lệch với giờ của họ. */
@Component
class VnpayGatewayAdapter implements VnpayGateway {

    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    /** Thứ tự trường được ký, theo tài liệu {@code querydr} của VNPay. */
    private static final List<String> QUERY_FIELDS = List.of(
            "vnp_RequestId", "vnp_Version", "vnp_Command", "vnp_TmnCode", "vnp_TxnRef", "vnp_TransactionDate",
            "vnp_CreateDate", "vnp_IpAddr", "vnp_OrderInfo");
    private static final List<String> QUERY_REPLY_FIELDS = List.of(
            "vnp_ResponseId", "vnp_Command", "vnp_ResponseCode", "vnp_Message", "vnp_TmnCode", "vnp_TxnRef",
            "vnp_Amount", "vnp_BankCode", "vnp_PayDate", "vnp_TransactionNo", "vnp_TransactionType",
            "vnp_TransactionStatus", "vnp_OrderInfo", "vnp_PromotionCode", "vnp_PromotionAmount");

    /** Hạn của một lần hỏi. Ứng dụng đang chờ {@code getMyPayment} nên không để lâu. */
    private static final Duration TIMEOUT = Duration.ofSeconds(8);

    private final RealTime realTime;
    private final RestClient client;
    private final String payUrl;
    private final String tmnCode;
    private final String hashSecret;
    private final String returnUrl;

    @Autowired
    VnpayGatewayAdapter(
            RealTime realTime,
            @Value("${gym.vnpay.pay-url}") String payUrl,
            @Value("${gym.vnpay.query-url}") String queryUrl,
            @Value("${gym.vnpay.tmn-code}") String tmnCode,
            @Value("${gym.vnpay.hash-secret}") String hashSecret,
            @Value("${gym.vnpay.return-url}") String returnUrl) {
        this(realTime, payUrl, queryUrl, tmnCode, hashSecret, returnUrl, TIMEOUT);
    }

    VnpayGatewayAdapter(
            RealTime realTime,
            String payUrl,
            String queryUrl,
            String tmnCode,
            String hashSecret,
            String returnUrl,
            Duration timeout) {
        JdkClientHttpRequestFactory requests =
                new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(timeout).build());
        requests.setReadTimeout(timeout);
        this.client = RestClient.builder().baseUrl(queryUrl).requestFactory(requests).build();
        this.realTime = realTime;
        this.payUrl = payUrl;
        this.tmnCode = tmnCode;
        this.hashSecret = hashSecret;
        this.returnUrl = returnUrl;
    }

    @Override
    public Link createPaymentLink(Order order) {
        Map<String, String> required = new LinkedHashMap<>();
        required.put("VNPAY_TMN_CODE", tmnCode);
        required.put("VNPAY_HASH_SECRET", hashSecret);
        required.put("VNPAY_RETURN_URL", returnUrl);
        requireConfigured(required);

        Instant createdAt = realTime.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = createdAt.plus(order.validFor());
        Map<String, String> params = Map.ofEntries(
                Map.entry("vnp_Version", "2.1.0"),
                Map.entry("vnp_Command", "pay"),
                Map.entry("vnp_TmnCode", tmnCode),
                Map.entry("vnp_Amount", Long.toString(order.amount() * 100)),
                Map.entry("vnp_CurrCode", "VND"),
                Map.entry("vnp_TxnRef", order.transactionRef()),
                Map.entry("vnp_OrderInfo", order.description()),
                Map.entry("vnp_OrderType", "other"),
                Map.entry("vnp_Locale", "vn"),
                Map.entry("vnp_ReturnUrl", returnUrl),
                Map.entry("vnp_IpAddr", order.clientIp()),
                Map.entry("vnp_CreateDate", TIMESTAMP.format(createdAt)),
                Map.entry("vnp_ExpireDate", TIMESTAMP.format(expiresAt)));
        String url = payUrl + "?" + VnpaySignature.hashData(params)
                + "&" + VnpaySignature.PARAMETER + "=" + new VnpaySignature(hashSecret).sign(params);
        return new Link(url, createdAt, expiresAt);
    }

    @Override
    public boolean isAuthentic(Map<String, String> params) {
        requireConfigured(Map.of("VNPAY_HASH_SECRET", hashSecret));
        return new VnpaySignature(hashSecret).matches(params, params.get(VnpaySignature.PARAMETER));
    }

    @Override
    public Optional<GatewayReport> query(String transactionRef, Instant createdAt) {
        ExternalCalls.requireNoTransaction("VNPay");
        requireConfigured(Map.of("VNPAY_TMN_CODE", tmnCode, "VNPAY_HASH_SECRET", hashSecret));
        VnpaySignature signature = new VnpaySignature(hashSecret);
        Map<String, String> request = new HashMap<>(Map.of(
                "vnp_RequestId", UUID.randomUUID().toString().replace("-", ""),
                "vnp_Version", "2.1.0",
                "vnp_Command", "querydr",
                "vnp_TmnCode", tmnCode,
                "vnp_TxnRef", transactionRef,
                "vnp_TransactionDate", TIMESTAMP.format(createdAt),
                "vnp_CreateDate", TIMESTAMP.format(realTime.now()),
                "vnp_IpAddr", "127.0.0.1",
                "vnp_OrderInfo", "Truy van " + transactionRef));
        request.put(VnpaySignature.PARAMETER, signature.signFields(request, QUERY_FIELDS));

        Map<String, String> reply = post(request);
        String code = reply.getOrDefault("vnp_ResponseCode", "");
        String signed = reply.get(VnpaySignature.PARAMETER);
        boolean authentic = signature.matchesFields(reply, QUERY_REPLY_FIELDS, signed);
        // Báo lỗi có thể không kèm chữ ký; nhận nhầm 91 thì IPN đến sau vẫn sửa được. Có chữ ký thì phải đúng.
        if (code.equals("91") && (authentic || signed == null || signed.isBlank())) {
            return Optional.empty();
        }
        if (!code.equals("00")) {
            throw new GatewayUnavailableException("vnp_ResponseCode " + (code.matches("\\w{1,10}") ? code : "lạ"));
        }
        if (!authentic) {
            throw new GatewayUnavailableException("phản hồi sai chữ ký");
        }
        if (!transactionRef.equals(reply.get("vnp_TxnRef")) || !tmnCode.equals(reply.get("vnp_TmnCode"))) {
            throw new GatewayUnavailableException("phản hồi của giao dịch khác");
        }
        GatewayOutcome outcome = GatewayOutcome.of(code, reply.get("vnp_TransactionStatus"));
        // 02, 03 là giao dịch hoàn tiền: "thành công" ở đây nghĩa là đã hoàn, không phải đã trả.
        boolean isRefund = List.of("02", "03").contains(reply.getOrDefault("vnp_TransactionType", ""));
        return Optional.of(GatewayReport.of(reply, isRefund ? GatewayOutcome.SUSPICIOUS : outcome));
    }

    /** Không đưa nội dung phản hồi hay thông điệp gốc vào lỗi. */
    private Map<String, String> post(Map<String, String> request) {
        byte[] body;
        try {
            body = client.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(byte[].class);
        } catch (RestClientResponseException e) {
            throw new GatewayUnavailableException("HTTP " + e.getStatusCode().value());
        } catch (RestClientException e) {
            throw new GatewayUnavailableException((e.getCause() == null ? e : e.getCause()).getClass().getSimpleName());
        }
        try {
            JsonNode reply = JsonMapper.shared().readTree(body == null ? new byte[0] : body);
            Map<String, String> fields = new HashMap<>();
            reply.properties().stream()
                    .filter(field -> field.getValue().isValueNode() && !field.getValue().isNull())
                    .forEach(field -> fields.put(field.getKey(), field.getValue().asString()));
            return fields;
        } catch (JacksonException e) {
            throw new GatewayUnavailableException("phản hồi không phải JSON");
        }
    }

    private static void requireConfigured(Map<String, String> variables) {
        String missing = String.join(", ", variables.entrySet().stream()
                .filter(variable -> variable.getValue().isBlank())
                .map(Map.Entry::getKey)
                .toList());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Chưa cấu hình VNPay, thiếu " + missing);
        }
    }
}

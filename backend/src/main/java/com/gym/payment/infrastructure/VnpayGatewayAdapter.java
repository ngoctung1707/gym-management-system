package com.gym.payment.infrastructure;

import com.gym.config.RealTime;
import com.gym.payment.domain.VnpayGateway;
import com.gym.payment.domain.VnpaySignature;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Dùng {@link RealTime}: VNPay từ chối giao dịch có giờ tạo, giờ hết hạn lệch với giờ của họ. */
@Component
class VnpayGatewayAdapter implements VnpayGateway {

    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final RealTime realTime;
    private final String payUrl;
    private final String tmnCode;
    private final String hashSecret;
    private final String returnUrl;

    VnpayGatewayAdapter(
            RealTime realTime,
            @Value("${gym.vnpay.pay-url}") String payUrl,
            @Value("${gym.vnpay.tmn-code}") String tmnCode,
            @Value("${gym.vnpay.hash-secret}") String hashSecret,
            @Value("${gym.vnpay.return-url}") String returnUrl) {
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
        return new Link(url, expiresAt);
    }

    @Override
    public boolean isAuthentic(Map<String, String> params) {
        requireConfigured(Map.of("VNPAY_HASH_SECRET", hashSecret));
        return new VnpaySignature(hashSecret).matches(params, params.get(VnpaySignature.PARAMETER));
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

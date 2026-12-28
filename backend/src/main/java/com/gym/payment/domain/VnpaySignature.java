package com.gym.payment.domain;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Chữ ký HMAC-SHA512 của VNPay (05 mục 11). */
public final class VnpaySignature {

    public static final String PARAMETER = "vnp_SecureHash";

    private static final String ALGORITHM = "HmacSHA512";
    private static final Set<String> NOT_SIGNED = Set.of(PARAMETER, "vnp_SecureHashType");

    private final SecretKeySpec key;

    public VnpaySignature(String secret) {
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    /** Chuỗi được ký, cũng là phần query của URL thanh toán. */
    public static String hashData(Map<String, String> params) {
        return new TreeMap<>(params).entrySet().stream()
                .filter(param -> !NOT_SIGNED.contains(param.getKey()))
                .filter(param -> param.getValue() != null && !param.getValue().isEmpty())
                .map(param -> encode(param.getKey()) + "=" + encode(param.getValue()))
                .collect(Collectors.joining("&"));
    }

    public String sign(Map<String, String> params) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return HexFormat.of().formatHex(mac.doFinal(hashData(params).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("JDK không hỗ trợ " + ALGORITHM, e);
        }
    }

    public boolean matches(Map<String, String> params, String signature) {
        // Thời gian so không phụ thuộc số ký tự đúng, để không dò được chữ ký.
        return signature != null && MessageDigest.isEqual(
                sign(params).getBytes(StandardCharsets.UTF_8),
                signature.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}

package com.gym.payment.domain;

import java.util.Map;
import java.util.TreeMap;

/**
 * Kết quả một giao dịch do VNPay báo, đã kiểm chữ ký.
 *
 * @param amount {@code vnp_Amount}, gấp 100 lần số tiền
 * @param payload tham số gốc để lưu lại, không gồm chữ ký
 */
public record GatewayReport(
        String transactionRef, long amount, GatewayOutcome outcome, String transactionNo, Map<String, String> payload) {

    /** @param params tham số {@code vnp_*} đã kiểm chữ ký */
    public static GatewayReport of(Map<String, String> params, GatewayOutcome outcome) {
        Map<String, String> payload = new TreeMap<>(params);
        payload.keySet().removeAll(VnpaySignature.NOT_SIGNED);
        return new GatewayReport(
                params.get("vnp_TxnRef"), amountOf(params), outcome, params.get("vnp_TransactionNo"), payload);
    }

    /** Không đọc được thì trả -1, không khớp với số tiền nào. */
    private static long amountOf(Map<String, String> params) {
        String amount = params.getOrDefault("vnp_Amount", "");
        return amount.matches("\\d{1,15}") ? Long.parseLong(amount) : -1;
    }
}

package com.gym.payment.domain;

import java.util.function.BooleanSupplier;

/**
 * Bảng quyết định khi VNPay báo kết quả (05 mục 11), dùng cho cả IPN và đối soát. VNPay gửi lại khi nhận 01, 04, 97, 99
 * và dừng khi nhận 00, 02.
 */
public enum IpnDecision {
    INVALID_SIGNATURE("97", "Invalid signature"),
    ORDER_NOT_FOUND("01", "Order not found"),
    INVALID_AMOUNT("04", "Invalid amount"),
    ALREADY_CONFIRMED("02", "Order already confirmed"),
    /** Khách chưa trả xong: giữ nguyên, đối soát sẽ hỏi tiếp. */
    STILL_PENDING("00", "Confirm Success"),
    MARK_FAILED("00", "Confirm Success"),
    MARK_SUCCESS_AND_ACTIVATE("00", "Confirm Success"),
    MARK_SUCCESS_REFUND_REQUIRED("00", "Confirm Success"),
    /** Lỗi ngoài dự kiến: đã hoàn tác, chờ VNPay gửi lại. */
    ERROR("99", "Unknown error");

    private final String rspCode;
    private final String message;

    IpnDecision(String rspCode, String message) {
        this.rspCode = rspCode;
        this.message = message;
    }

    /**
     * @param status {@code null} khi không có giao dịch
     * @param amount số tiền phải trả, tính bằng đồng
     * @param gatewayAmount {@code vnp_Amount}, gấp 100 lần số tiền
     * @param activation kích hoạt gói, trả {@code false} khi gói không còn chờ thanh toán. Chỉ được gọi khi tiền đã về
     *         mà giao dịch chưa ghi nhận
     */
    public static IpnDecision decide(
            boolean signatureValid,
            PaymentStatus status,
            long amount,
            long gatewayAmount,
            GatewayOutcome outcome,
            BooleanSupplier activation) {
        if (!signatureValid) {
            return INVALID_SIGNATURE;
        }
        if (status == null) {
            return ORDER_NOT_FOUND;
        }
        if (gatewayAmount != amount * 100) {
            return INVALID_AMOUNT;
        }
        if (status == PaymentStatus.SUCCESS || status == PaymentStatus.REFUNDED) {
            return ALREADY_CONFIRMED;
        }
        if (outcome == GatewayOutcome.PAID) {
            return activation.getAsBoolean() ? MARK_SUCCESS_AND_ACTIVATE : MARK_SUCCESS_REFUND_REQUIRED;
        }
        if (status == PaymentStatus.FAILED) {
            return ALREADY_CONFIRMED;
        }
        return outcome == GatewayOutcome.UNFINISHED ? STILL_PENDING : MARK_FAILED;
    }

    public String rspCode() {
        return rspCode;
    }

    public String message() {
        return message;
    }
}

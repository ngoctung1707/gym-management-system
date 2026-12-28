package com.gym.payment.application;

/** Kết quả trả cho VNPay (05 mục 11). VNPay gửi lại khi nhận 01, 04, 97, 99 và dừng khi nhận 00, 02. */
public enum IpnResult {
    ORDER_NOT_FOUND("01", "Order not found"),
    INVALID_SIGNATURE("97", "Invalid signature"),
    ERROR("99", "Unknown error");

    private final String code;
    private final String message;

    IpnResult(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String code() {
        return code;
    }

    public String message() {
        return message;
    }
}

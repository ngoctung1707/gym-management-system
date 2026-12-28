package com.gym.payment.domain;

/** VNPay nói gì về một giao dịch. */
public enum GatewayOutcome {
    PAID,
    /** Khách chưa trả xong, chưa kết luận được. */
    UNFINISHED,
    FAILED,
    /** Không thành công nhưng khách có thể đã bị trừ tiền, hoặc tiền đang được hoàn: cần người kiểm tra. */
    SUSPICIOUS;

    private static final String OK = "00";

    /**
     * Phải đủ cả hai mã bằng {@code 00} mới là đã trả tiền. Riêng {@code querydr}: {@code vnp_ResponseCode} chỉ nói việc
     * hỏi có thành công không, kết quả trả tiền nằm ở {@code vnp_TransactionStatus}.
     */
    public static GatewayOutcome of(String responseCode, String transactionStatus) {
        if ("07".equals(responseCode)) {
            return SUSPICIOUS;
        }
        if (transactionStatus == null || !OK.equals(responseCode)) {
            return FAILED;
        }
        return switch (transactionStatus) {
            case OK -> PAID;
            case "01" -> UNFINISHED;
            case "04", "05", "06", "07", "09" -> SUSPICIOUS;
            default -> FAILED;
        };
    }
}

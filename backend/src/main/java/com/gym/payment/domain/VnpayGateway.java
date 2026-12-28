package com.gym.payment.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** Cổng thanh toán VNPay. Thiếu cấu hình thì các phương thức ném {@link IllegalStateException}. */
public interface VnpayGateway {

    Link createPaymentLink(Order order);

    /** Tham số {@code vnp_*} có đúng là do VNPay gửi không. */
    boolean isAuthentic(Map<String, String> params);

    /**
     * Hỏi kết quả một giao dịch ({@code querydr}). Gọi mạng nên không được gọi khi đang mở transaction.
     *
     * @param createdAt {@link Link#createdAt} của chính giao dịch đó
     * @return trống khi VNPay không có giao dịch này: khách chưa mở trang thanh toán
     * @throws GatewayUnavailableException khi chưa biết kết quả, phải hỏi lại sau
     */
    Optional<GatewayReport> query(String transactionRef, Instant createdAt);

    /**
     * Giới hạn theo tài liệu PAY của VNPay.
     *
     * @param amount số tiền tính bằng đồng
     * @param description tiếng Việt không dấu, không ký tự đặc biệt
     */
    record Order(String transactionRef, long amount, String description, String clientIp, Duration validFor) {

        private static final Pattern DESCRIPTION = Pattern.compile("[A-Za-z0-9 ]{1,255}");
        private static final Pattern IP = Pattern.compile("[0-9A-Fa-f.:]{7,45}");
        private static final long MAX_AMOUNT = 9_999_999_999L;

        public Order {
            require(TransactionRef.isWellFormed(transactionRef), "Mã giao dịch");
            require(amount > 0 && amount <= MAX_AMOUNT, "Số tiền");
            require(DESCRIPTION.matcher(description).matches(), "Nội dung thanh toán");
            require(IP.matcher(clientIp).matches(), "Địa chỉ IP");
            require(validFor.isPositive(), "Thời hạn thanh toán");
        }

        private static void require(boolean valid, String field) {
            if (!valid) {
                throw new IllegalArgumentException(field + " không hợp lệ với VNPay");
            }
        }
    }

    /** Hai mốc giờ theo giờ thật, không theo giờ giả lập. */
    record Link(String url, Instant createdAt, Instant expiresAt) {
    }
}

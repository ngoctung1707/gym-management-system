package com.gym.payment.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Một lần trả tiền cho một gói. Một gói có thể có nhiều giao dịch, chỉ một giao dịch được tính. */
@Entity
public class Payment {

    private static final Duration CHECK_EVERY = Duration.ofSeconds(30);
    /** Phải muộn hơn {@link #UNVERIFIABLE_AFTER}, để lần hỏi dùng kết luận không bị giãn ra. */
    private static final Duration CHECK_RARELY_AFTER = Duration.ofHours(2);
    private static final Duration CHECK_RARELY = Duration.ofHours(1);
    private static final Duration ABANDONED_AFTER = Duration.ofMinutes(3);
    private static final Duration UNVERIFIABLE_AFTER = Duration.ofMinutes(60);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Không ánh xạ thành quan hệ: khóa giao dịch không được kéo theo bản đọc sớm của gói (01 mục 9). */
    private Long membershipId;

    private String transactionRef;

    @Enumerated(EnumType.STRING)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private long amount;
    private boolean refundRequired;
    private String gatewayTransactionNo;

    /** Tham số VNPay gửi, không gồm chữ ký. */
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> gatewayPayload;

    /** Admin thu tiền tại quầy. */
    private Long recordedById;

    /** Hạn của link VNPay, theo giờ thật. */
    private Instant expiresAt;

    /** {@code vnp_CreateDate} đã gửi, theo giờ thật. */
    private Instant gatewayCreatedAt;

    /** Lần gần nhất hỏi VNPay, theo giờ thật. */
    private Instant gatewayCheckedAt;

    /** Theo {@code Clock}, cùng nguồn giờ với ngày của gói. */
    private Instant paidAt;

    private Instant createdAt;

    protected Payment() {
    }

    public static Payment online(
            Long membershipId, String transactionRef, long amount, VnpayGateway.Link link, Instant now) {
        Payment payment = new Payment(membershipId, transactionRef, PaymentMethod.VNPAY, amount, now);
        payment.status = PaymentStatus.PENDING;
        payment.gatewayCreatedAt = link.createdAt();
        payment.expiresAt = link.expiresAt();
        return payment;
    }

    /** Admin đã cầm tiền hoặc thấy tiền về tài khoản. */
    public static Payment atCounter(
            Long membershipId,
            String transactionRef,
            PaymentMethod method,
            long amount,
            Long recordedById,
            Instant now) {
        if (method == PaymentMethod.VNPAY) {
            throw new IllegalArgumentException("Tại quầy chỉ thu tiền mặt hoặc chuyển khoản");
        }
        Payment payment = new Payment(membershipId, transactionRef, method, amount, now);
        payment.status = PaymentStatus.SUCCESS;
        payment.recordedById = recordedById;
        payment.paidAt = now;
        return payment;
    }

    private Payment(Long membershipId, String transactionRef, PaymentMethod method, long amount, Instant now) {
        this.membershipId = membershipId;
        this.transactionRef = transactionRef;
        this.method = method;
        this.amount = amount;
        this.createdAt = now;
    }

    /** @param refundRequired tiền đã về nhưng không dùng được cho gói nào */
    public void succeed(GatewayReport report, boolean refundRequired, Instant now) {
        if (status != PaymentStatus.PENDING && status != PaymentStatus.FAILED) {
            throw new IllegalStateException("Giao dịch " + status + " không thể thành công lần nữa");
        }
        status = PaymentStatus.SUCCESS;
        this.refundRequired = refundRequired;
        paidAt = now;
        keep(report);
    }

    public void fail(GatewayReport report) {
        abandon();
        keep(report);
    }

    /** Link đã hết hạn mà không thấy khách trả tiền. */
    public void abandon() {
        if (status != PaymentStatus.PENDING) {
            throw new IllegalStateException("Giao dịch " + status + " không thể thất bại");
        }
        status = PaymentStatus.FAILED;
    }

    private void keep(GatewayReport report) {
        gatewayTransactionNo = report.transactionNo();
        gatewayPayload = report.payload();
    }

    /**
     * Đã đến lúc hỏi VNPay chưa. Các mốc theo giờ thật: khách trả tiền và VNPay xử lý theo giờ thật, tua giờ demo không
     * làm nhanh hơn. VNPay từ chối câu hỏi trùng trong một khoảng ngắn nên không hỏi dồn dập.
     */
    public boolean canCheck(Instant realNow) {
        if (status != PaymentStatus.PENDING || gatewayCreatedAt.plus(CHECK_EVERY).isAfter(realNow)) {
            return false;
        }
        // Quá lâu mà vẫn chưa kết luận được (sai số tiền, lỗi lặp lại): hỏi thưa ra, không bỏ hẳn.
        Duration interval = expiresAt.plus(CHECK_RARELY_AFTER).isAfter(realNow) ? CHECK_EVERY : CHECK_RARELY;
        return gatewayCheckedAt == null || !gatewayCheckedAt.plus(interval).isAfter(realNow);
    }

    public void checkedAt(Instant realNow) {
        gatewayCheckedAt = realNow;
    }

    /** Link hết hạn đủ lâu để khách đang nhập OTP cũng đã xong: VNPay vẫn báo chưa trả thì kết luận được. */
    public boolean isAbandoned(Instant realNow) {
        return status == PaymentStatus.PENDING && !expiresAt.plus(ABANDONED_AFTER).isAfter(realNow);
    }

    /** Link hết hạn đã lâu mà vẫn không hỏi được VNPay: thôi chờ, để người tra. */
    public boolean isUnverifiable(Instant realNow) {
        return status == PaymentStatus.PENDING && !expiresAt.plus(UNVERIFIABLE_AFTER).isAfter(realNow);
    }

    public Long id() {
        return id;
    }

    public Long membershipId() {
        return membershipId;
    }

    public String transactionRef() {
        return transactionRef;
    }

    public PaymentMethod method() {
        return method;
    }

    public PaymentStatus status() {
        return status;
    }

    public long amount() {
        return amount;
    }

    public boolean refundRequired() {
        return refundRequired;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public Instant gatewayCreatedAt() {
        return gatewayCreatedAt;
    }

    public Instant gatewayCheckedAt() {
        return gatewayCheckedAt;
    }

    public Instant paidAt() {
        return paidAt;
    }

    public Instant createdAt() {
        return createdAt;
    }
}

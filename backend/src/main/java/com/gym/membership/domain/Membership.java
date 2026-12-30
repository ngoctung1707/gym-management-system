package com.gym.membership.domain;

import com.gym.config.ErrorCode;
import com.gym.config.IllegalStateTransitionException;
import com.gym.membership.MembershipStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
public class Membership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long memberId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "package_id")
    private MembershipPackage membershipPackage;

    /** Gói đang dùng lúc đăng ký. */
    private Long previousId;

    /** Nguyện vọng của hội viên; người phụ trách thật do Admin phân công. */
    @Column(updatable = false)
    private Long preferredTrainerId;

    @Enumerated(EnumType.STRING)
    private MembershipStatus status;

    private long price;
    private LocalDate startDate;
    private LocalDate endDate;
    private Instant paymentDeadline;

    /** Lúc bắt đầu có hiệu lực, không phải lúc trả tiền. */
    private Instant activatedAt;

    private Instant cancelledAt;
    private String cancelReason;

    @Column(updatable = false)
    private Long createdById;

    private Instant createdAt;

    protected Membership() {
    }

    /** Giữ giá và số ngày lúc đăng ký: Admin sửa gói sau đó không đổi những gì hội viên đã chọn. */
    public static Membership register(
            Long memberId,
            MembershipPackage chosen,
            Long previousId,
            Long preferredTrainerId,
            MembershipDates expected,
            Instant paymentDeadline,
            Long createdById,
            Instant now) {
        Membership membership = new Membership();
        membership.memberId = memberId;
        membership.membershipPackage = chosen;
        membership.previousId = previousId;
        membership.preferredTrainerId = preferredTrainerId;
        membership.status = MembershipStatus.PENDING_PAYMENT;
        membership.price = chosen.terms().price();
        membership.startDate = expected.startDate();
        membership.endDate = expected.endDate();
        membership.paymentDeadline = paymentDeadline;
        membership.createdById = createdById;
        membership.createdAt = now;
        return membership;
    }

    /** Đã trả tiền: có hiệu lực ngay, hoặc chờ gói đang dùng hết hạn. */
    public void activate(MembershipDates dates, Instant now) {
        require(MembershipStatus.PENDING_PAYMENT);
        startDate = dates.startDate();
        endDate = dates.endDate();
        status = dates.status();
        if (status == MembershipStatus.ACTIVE) {
            activatedAt = now;
        }
    }

    /** Gói nối tiếp tới ngày bắt đầu. */
    public void start(Instant now) {
        require(MembershipStatus.UPCOMING);
        status = MembershipStatus.ACTIVE;
        activatedAt = now;
    }

    public void expire() {
        require(MembershipStatus.ACTIVE);
        status = MembershipStatus.EXPIRED;
    }

    public void cancel(String reason, Instant now) {
        require(MembershipStatus.PENDING_PAYMENT);
        status = MembershipStatus.CANCELLED;
        cancelReason = reason;
        cancelledAt = now;
    }

    private void require(MembershipStatus expected) {
        if (status != expected) {
            // Người dùng chỉ gặp lỗi này khi hủy hoặc trả tiền; hai chuyển đổi còn lại do tác vụ gọi.
            throw new IllegalStateTransitionException(ErrorCode.MEMBERSHIP_NOT_PAYABLE);
        }
    }

    /** Đúng hạn cũng tính là quá hạn. */
    public boolean isPaymentOverdue(Instant now) {
        return status == MembershipStatus.PENDING_PAYMENT && !paymentDeadline.isAfter(now);
    }

    /** Gói {@code ACTIVE} đã qua ngày cuối: tác vụ chuyển ngày chưa chạy tới. */
    public boolean isOutdated(LocalDate today) {
        return status == MembershipStatus.ACTIVE && endDate.isBefore(today);
    }

    /** Gói đang dùng, kể cả đang bảo lưu; mỗi hội viên có tối đa một ({@code ux_membership_current}). */
    public boolean isCurrent() {
        return status == MembershipStatus.ACTIVE || status == MembershipStatus.PAUSED;
    }

    public int durationDays() {
        return (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    public Long id() {
        return id;
    }

    public Long memberId() {
        return memberId;
    }

    public MembershipPackage membershipPackage() {
        return membershipPackage;
    }

    public Long previousId() {
        return previousId;
    }

    public MembershipStatus status() {
        return status;
    }

    public long price() {
        return price;
    }

    public LocalDate startDate() {
        return startDate;
    }

    public LocalDate endDate() {
        return endDate;
    }

    public Instant paymentDeadline() {
        return paymentDeadline;
    }

    public String cancelReason() {
        return cancelReason;
    }

    public Instant createdAt() {
        return createdAt;
    }
}

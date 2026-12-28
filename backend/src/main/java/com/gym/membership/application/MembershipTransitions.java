package com.gym.membership.application;

import com.gym.membership.MembershipActivated;
import com.gym.membership.MembershipEnded;
import com.gym.membership.domain.Membership;
import com.gym.membership.domain.MembershipRepository;
import com.gym.membership.domain.MembershipStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Các chuyển đổi trạng thái theo thời gian. Tác vụ định kỳ gọi; đăng ký và kích hoạt cũng gọi trước, vì tác vụ có thể
 * chưa chạy tới hội viên này. Nơi gọi đã mở transaction và đã khóa {@code member}.
 */
@Component
class MembershipTransitions {

    private static final String OVERDUE = "Quá hạn thanh toán";

    private final MembershipRepository memberships;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    MembershipTransitions(MembershipRepository memberships, ApplicationEventPublisher events, Clock clock) {
        this.memberships = memberships;
        this.events = events;
        this.clock = clock;
    }

    /** Sang ngày mới: hết hạn, bắt đầu gói nối tiếp. Trả {@code true} khi có gói đổi trạng thái. */
    boolean advance(long memberId, LocalDate date) {
        List<Membership> open = memberships.lockOpen(memberId);
        List<Membership> ended = new ArrayList<>();
        open.stream().filter(m -> m.isOutdated(date)).forEach(m -> {
            m.expire();
            ended.add(m);
        });
        // ux_membership_current kiểm tra từng câu lệnh: gói cũ phải rời ACTIVE trong CSDL trước khi gói nối tiếp vào.
        memberships.flush();

        Membership started = open.stream().anyMatch(Membership::isCurrent) ? null : open.stream()
                .filter(m -> m.status() == MembershipStatus.UPCOMING && !m.startDate().isAfter(date))
                .findFirst()
                .orElse(null);
        if (started != null) {
            started.start(clock.instant());
            // Máy tắt nhiều ngày: gói nối tiếp cũng có thể đã hết hạn.
            if (started.isOutdated(date)) {
                started.expire();
                ended.add(started);
                started = null;
            }
            memberships.flush();
        }

        // Phát sau cùng để người nghe thấy trạng thái cuối.
        boolean replaced = started != null;
        ended.forEach(m -> events.publishEvent(new MembershipEnded(memberId, m.id(), m.endDate(), replaced)));
        if (started != null) {
            events.publishEvent(new MembershipActivated(memberId, started.id(), started.startDate(), started.endDate()));
        }
        return started != null || !ended.isEmpty();
    }

    /** Hủy gói quá hạn thanh toán (BR-02). Trả {@code true} khi có gói bị hủy. */
    boolean cancelOverdue(long memberId) {
        Instant now = clock.instant();
        Membership overdue = memberships.lockOpen(memberId).stream()
                .filter(m -> m.isPaymentOverdue(now))
                .findFirst()
                .orElse(null);
        if (overdue == null) {
            return false;
        }
        overdue.cancel(OVERDUE, now);
        // ux_membership_pending: gói cũ phải rời PENDING_PAYMENT trong CSDL trước khi ghi gói vừa đăng ký.
        memberships.flush();
        return true;
    }
}

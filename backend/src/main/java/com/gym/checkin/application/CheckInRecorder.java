package com.gym.checkin.application;

import com.gym.checkin.CheckInMethod;
import com.gym.checkin.CheckInRecorded;
import com.gym.checkin.CheckInRejected;
import com.gym.checkin.RejectionReason;
import com.gym.checkin.domain.CheckIn;
import com.gym.checkin.domain.CheckInRejection;
import com.gym.checkin.domain.CheckInRejectionRepository;
import com.gym.checkin.domain.CheckInRepository;
import com.gym.checkin.domain.KioskDevice;
import com.gym.checkin.domain.KioskDeviceRepository;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.identity.IdentityApi;
import com.gym.membership.MembershipApi;
import com.gym.membership.MembershipInfo;
import com.gym.membership.MembershipStanding;
import com.gym.profile.MemberContact;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phần xét và ghi một lượt check-in, dùng chung cho mọi cách check-in.
 *
 * <p>Trả kết quả từ chối chứ không ném lỗi: ném trong transaction thì dòng {@code check_in_rejection} và bước chuyển
 * ngày của gói cũng bị hủy. Nơi gọi ném lỗi sau khi transaction đã lưu.
 */
@Component
class CheckInRecorder {

    private final CheckInRepository checkIns;
    private final CheckInRejectionRepository rejections;
    private final KioskDeviceRepository devices;
    private final ProfileApi profiles;
    private final IdentityApi accounts;
    private final MembershipApi memberships;
    private final SettingService settings;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    CheckInRecorder(
            CheckInRepository checkIns,
            CheckInRejectionRepository rejections,
            KioskDeviceRepository devices,
            ProfileApi profiles,
            IdentityApi accounts,
            MembershipApi memberships,
            SettingService settings,
            ApplicationEventPublisher events,
            Clock clock) {
        this.checkIns = checkIns;
        this.rejections = rejections;
        this.devices = devices;
        this.profiles = profiles;
        this.accounts = accounts;
        this.memberships = memberships;
        this.settings = settings;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Đã biết là ai: xét tài khoản, gói, chống quét lặp (BR-07) rồi ghi.
     *
     * @param similarity {@code null} khi không check-in bằng khuôn mặt
     */
    @Transactional
    public Outcome record(long memberId, CheckInMethod method, long kioskDeviceId, Double similarity) {
        profiles.lockMember(memberId);
        if (!accounts.isInService(profiles.findMember(memberId).orElseThrow().userId())) {
            return reject(memberId, method, kioskDeviceId, RejectionReason.ACCOUNT_LOCKED);
        }
        MembershipStanding standing = memberships.lockStanding(memberId);
        if (standing.active() == null) {
            return reject(memberId, method, kioskDeviceId, reasonOf(standing));
        }

        Instant now = clock.instant();
        Duration dedup = Duration.ofMinutes(settings.getInt(SettingKey.CHECKIN_DEDUP_MINUTES));
        MemberContact member = contactOf(memberId);
        // Chỉ xét tới hiện tại: giờ giả lập lùi lại thì lượt "ở tương lai" không được chặn người này.
        CheckIn recent = checkIns.findWithin(memberId, now.minus(dedup), now, Limit.of(1)).stream()
                .findFirst()
                .orElse(null);
        if (recent != null) {
            return Outcome.accepted(member, standing.active(), recent.checkedInAt(), true);
        }

        LocalDate today = LocalDate.ofInstant(now, clock.getZone());
        CheckIn saved = checkIns.save(CheckIn.atKiosk(
                memberId, standing.active().id(), method, kioskDeviceId, similarity, now, today));
        events.publishEvent(new CheckInRecorded(
                saved.id(), member, method, now, today, kioskName(kioskDeviceId), null));
        return Outcome.accepted(member, standing.active(), now, false);
    }

    /** Không biết là ai. */
    @Transactional
    public Outcome rejectUnknown(CheckInMethod method, long kioskDeviceId, RejectionReason reason) {
        return reject(null, method, kioskDeviceId, reason);
    }

    private Outcome reject(Long memberId, CheckInMethod method, long kioskDeviceId, RejectionReason reason) {
        Instant now = clock.instant();
        rejections.save(new CheckInRejection(memberId, kioskDeviceId, method, reason, now));
        events.publishEvent(new CheckInRejected(
                memberId == null ? null : contactOf(memberId), method, reason, now, kioskName(kioskDeviceId)));
        return new Outcome(reason, null, null, null, false);
    }

    private static RejectionReason reasonOf(MembershipStanding standing) {
        return switch (standing.status()) {
            case null -> RejectionReason.NO_MEMBERSHIP;
            case PAUSED -> RejectionReason.MEMBERSHIP_PAUSED;
            case UPCOMING -> RejectionReason.MEMBERSHIP_UPCOMING;
            case EXPIRED -> RejectionReason.MEMBERSHIP_EXPIRED;
            case ACTIVE, PENDING_PAYMENT, CANCELLED ->
                throw new IllegalStateException("Không phải lý do từ chối: " + standing.status());
        };
    }

    private MemberContact contactOf(long memberId) {
        return profiles.findContacts(List.of(memberId)).get(memberId);
    }

    private String kioskName(long kioskDeviceId) {
        return devices.findById(kioskDeviceId).map(KioskDevice::name).orElseThrow();
    }

    /** @param rejection {@code null} khi được vào; các phần còn lại chỉ có khi được vào */
    record Outcome(
            RejectionReason rejection,
            MemberContact member,
            MembershipInfo membership,
            Instant checkedInAt,
            boolean alreadyCheckedIn) {

        static Outcome accepted(
                MemberContact member, MembershipInfo membership, Instant checkedInAt, boolean alreadyCheckedIn) {
            return new Outcome(null, member, membership, checkedInAt, alreadyCheckedIn);
        }
    }
}

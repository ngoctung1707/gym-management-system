package com.gym.checkin.api;

import com.gym.checkin.CheckInMethod;
import com.gym.checkin.CheckInRecorded;
import com.gym.checkin.CheckInRejected;
import com.gym.checkin.RejectionReason;
import com.gym.checkin.application.CheckInFeedEntry;
import com.gym.checkin.domain.CheckInResult;
import com.gym.profile.MemberContact;
import java.time.Instant;

/** Schema {@code CheckInFeedItem}, dùng cho cả danh sách và kênh {@code /topic/admin/check-ins}. */
record CheckInFeedItem(
        Instant occurredAt,
        CheckInResult result,
        CheckInMethod method,
        MemberRef member,
        RejectionReason reasonCode,
        String note,
        String kioskName) {

    static CheckInFeedItem of(CheckInFeedEntry entry) {
        return new CheckInFeedItem(
                entry.occurredAt(),
                entry.reason() == null ? CheckInResult.ACCEPTED : CheckInResult.REJECTED,
                entry.method(),
                MemberRef.of(entry.member()),
                entry.reason(),
                entry.note(),
                entry.kioskName());
    }

    static CheckInFeedItem of(CheckInRecorded event) {
        return new CheckInFeedItem(
                event.checkedInAt(),
                CheckInResult.ACCEPTED,
                event.method(),
                MemberRef.of(event.member()),
                null,
                event.note(),
                event.kioskName());
    }

    static CheckInFeedItem of(CheckInRejected event) {
        return new CheckInFeedItem(
                event.occurredAt(),
                CheckInResult.REJECTED,
                event.method(),
                MemberRef.of(event.member()),
                event.reason(),
                null,
                event.kioskName());
    }

    /** @param avatarUrl luôn {@code null} tới khi có ảnh đại diện (T2-12) */
    record MemberRef(long memberId, String memberCode, String fullName, String phone, String avatarUrl) {

        static MemberRef of(MemberContact member) {
            return member == null
                    ? null
                    : new MemberRef(member.memberId(), member.memberCode(), member.fullName(), member.phone(), null);
        }
    }
}

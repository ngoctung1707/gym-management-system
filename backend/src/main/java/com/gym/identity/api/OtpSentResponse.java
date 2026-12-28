package com.gym.identity.api;

import com.gym.identity.application.OtpTicket;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Schema {@code OtpSent}. */
record OtpSentResponse(String maskedEmail, OffsetDateTime expiresAt, OffsetDateTime resendAfter) {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    static OtpSentResponse of(OtpTicket ticket) {
        return new OtpSentResponse(mask(ticket.email()), local(ticket.expiresAt()), local(ticket.resendAfter()));
    }

    /** {@code ha@example.com} thành {@code h***@example.com}. Chữ không phải email thì che hết. */
    private static String mask(String email) {
        int at = email.lastIndexOf('@');
        return at < 1 ? "***" : email.substring(0, email.offsetByCodePoints(0, 1)) + "***" + email.substring(at);
    }

    private static OffsetDateTime local(Instant instant) {
        return instant.atZone(VIETNAM).toOffsetDateTime();
    }
}
